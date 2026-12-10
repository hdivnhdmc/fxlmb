package com.fxnl.launcher.minecraft;

import android.content.Context;
import com.fxnl.launcher.downloads.DownloadManager;
import com.fxnl.launcher.logs.LogManager;
import com.fxnl.launcher.storage.StorageManager;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import okhttp3.Request;
import okhttp3.Response;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class VersionManager {
    public static final String MANIFEST_URL = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";
    private static VersionManager instance;
    private final Context context;
    private final StorageManager storage;
    private final File cacheFile;

    private VersionManager(Context context) {
        this.context = context.getApplicationContext();
        this.storage = StorageManager.getInstance(context);
        this.cacheFile = new File(storage.getVersionsDir(), "version_manifest_v2.json");
    }

    public static synchronized VersionManager getInstance(Context context) {
        if (instance == null) {
            instance = new VersionManager(context);
        }
        return instance;
    }

    public List<MinecraftVersion> fetchVersions(boolean forceRefresh) throws IOException {
        String jsonStr;
        if (forceRefresh || !cacheFile.exists()) {
            Request req = new Request.Builder().url(MANIFEST_URL).get().build();
            try (Response resp = DownloadManager.getInstance(context).getHttpClient().newCall(req).execute()) {
                if (!resp.isSuccessful() || resp.body() == null) {
                    if (cacheFile.exists()) {
                        jsonStr = readCache();
                    } else {
                        throw new IOException("Failed to fetch Mojang manifest: HTTP " + resp.code());
                    }
                } else {
                    jsonStr = resp.body().string();
                    try (FileWriter fw = new FileWriter(cacheFile)) {
                        fw.write(jsonStr);
                    }
                }
            }
        } else {
            jsonStr = readCache();
        }
        return parseManifest(jsonStr);
    }

    private String readCache() throws IOException {
        StringBuilder sb = new StringBuilder();
        try (FileReader fr = new FileReader(cacheFile)) {
            char[] buf = new char[8192];
            int n;
            while ((n = fr.read(buf)) != -1) sb.append(buf, 0, n);
        }
        return sb.toString();
    }

    private List<MinecraftVersion> parseManifest(String raw) {
        List<MinecraftVersion> list = new ArrayList<>();
        JsonObject root = JsonParser.parseString(raw).getAsJsonObject();
        JsonArray arr = root.getAsJsonArray("versions");
        for (JsonElement el : arr) {
            JsonObject o = el.getAsJsonObject();
            MinecraftVersion v = new MinecraftVersion();
            v.id = o.get("id").getAsString();
            v.type = o.get("type").getAsString();
            v.url = o.get("url").getAsString();
            v.releaseTime = o.has("releaseTime") ? o.get("releaseTime").getAsString() : "";
            v.sha1 = o.has("sha1") ? o.get("sha1").getAsString() : "";
            v.installed = isVersionInstalled(v.id);
            list.add(v);
        }
        return list;
    }

    public boolean isVersionInstalled(String versionId) {
        if (versionId == null || versionId.isEmpty()) return false;
        File verDir = new File(storage.getVersionsDir(), versionId);
        File json = new File(verDir, versionId + ".json");
        File jar = new File(verDir, versionId + ".jar");
        return json.exists() && jar.exists() && jar.length() > 0;
    }
}
