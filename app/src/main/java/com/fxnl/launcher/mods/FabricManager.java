package com.fxnl.launcher.mods;

import android.content.Context;
import com.fxnl.launcher.downloads.DownloadManager;
import com.fxnl.launcher.downloads.DownloadTask;
import com.fxnl.launcher.storage.StorageManager;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import okhttp3.Request;
import okhttp3.Response;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class FabricManager {
    public static List<String> getLoaderVersions(Context context, String mcVersion) throws IOException {
        String url = "https://meta.fabricmc.net/v2/versions/loader/" + mcVersion;
        Request req = new Request.Builder().url(url).get().build();
        try (Response resp = DownloadManager.getInstance(context).getHttpClient().newCall(req).execute()) {
            if (!resp.isSuccessful() || resp.body() == null) {
                throw new IOException("Fabric Meta HTTP " + resp.code());
            }
            JsonArray arr = JsonParser.parseString(resp.body().string()).getAsJsonArray();
            List<String> out = new ArrayList<>();
            for (JsonElement el : arr) {
                JsonObject loader = el.getAsJsonObject().getAsJsonObject("loader");
                out.add(loader.get("version").getAsString());
            }
            return out;
        }
    }

    public static String installFabricProfile(Context context, String mcVersion, String loaderVersion) throws IOException {
        String url = "https://meta.fabricmc.net/v2/versions/loader/" + mcVersion + "/" + loaderVersion + "/profile/json";
        Request req = new Request.Builder().url(url).get().build();
        try (Response resp = DownloadManager.getInstance(context).getHttpClient().newCall(req).execute()) {
            if (!resp.isSuccessful() || resp.body() == null) {
                throw new IOException("Failed to fetch Fabric profile: HTTP " + resp.code());
            }
            String json = resp.body().string();
            JsonObject obj = JsonParser.parseString(json).getAsJsonObject();
            String id = obj.get("id").getAsString();
            File verDir = new File(StorageManager.getInstance(context).getVersionsDir(), id);
            verDir.mkdirs();
            try (FileWriter fw = new FileWriter(new File(verDir, id + ".json"))) {
                fw.write(json);
            }
            JsonArray libs = obj.getAsJsonArray("libraries");
            for (JsonElement el : libs) {
                JsonObject lib = el.getAsJsonObject();
                String name = lib.get("name").getAsString();
                String baseUrl = lib.has("url") ? lib.get("url").getAsString() : "https://maven.fabricmc.net/";
                String path = mavenToPath(name);
                File dest = StorageManager.safeResolveChild(StorageManager.getInstance(context).getLibrariesDir(), path);
                DownloadManager.getInstance(context).downloadBlocking(
                        new DownloadTask("fab-" + name, dest.getName(), baseUrl + path, dest, null, null));
            }
            return id;
        }
    }

    public static String mavenToPath(String coord) {
        String[] parts = coord.split(":");
        String group = parts[0].replace('.', '/');
        String artifact = parts[1];
        String version = parts[2];
        return group + "/" + artifact + "/" + version + "/" + artifact + "-" + version + ".jar";
    }
}
