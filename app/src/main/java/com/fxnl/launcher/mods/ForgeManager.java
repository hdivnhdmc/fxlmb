package com.fxnl.launcher.mods;

import android.content.Context;
import com.fxnl.launcher.downloads.DownloadManager;
import com.fxnl.launcher.downloads.DownloadTask;
import com.fxnl.launcher.storage.StorageManager;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import okhttp3.Request;
import okhttp3.Response;
import java.io.File;
import java.io.IOException;

public class ForgeManager {
    private static final String PROMOTIONS_URL = "https://files.minecraftforge.net/net/minecraftforge/forge/promotions_slim.json";

    public static String getRecommendedForgeVersion(Context context, String mcVersion) throws IOException {
        Request req = new Request.Builder().url(PROMOTIONS_URL).get().build();
        try (Response resp = DownloadManager.getInstance(context).getHttpClient().newCall(req).execute()) {
            if (!resp.isSuccessful() || resp.body() == null) {
                throw new IOException("Forge promotions HTTP " + resp.code());
            }
            JsonObject root = JsonParser.parseString(resp.body().string()).getAsJsonObject();
            JsonObject promos = root.getAsJsonObject("promos");
            if (promos.has(mcVersion + "-recommended")) {
                return promos.get(mcVersion + "-recommended").getAsString();
            }
            if (promos.has(mcVersion + "-latest")) {
                return promos.get(mcVersion + "-latest").getAsString();
            }
            return null;
        }
    }

    public static File downloadForgeInstaller(Context context, String mcVersion, String forgeVersion) throws IOException {
        String full = mcVersion + "-" + forgeVersion;
        String url = "https://maven.minecraftforge.net/net/minecraftforge/forge/" + full + "/forge-" + full + "-installer.jar";
        File dest = new File(StorageManager.getInstance(context).getTempDir(), "forge-" + full + "-installer.jar");
        DownloadTask task = new DownloadTask("forge-" + full, dest.getName(), url, dest, null, null);
        if (!DownloadManager.getInstance(context).downloadBlocking(task)) {
            throw new IOException("Forge installer download failed: " + task.errorMessage);
        }
        return dest;
    }
}
