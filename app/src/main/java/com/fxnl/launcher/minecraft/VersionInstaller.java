package com.fxnl.launcher.minecraft;

import android.content.Context;
import com.fxnl.launcher.downloads.DownloadManager;
import com.fxnl.launcher.downloads.DownloadTask;
import com.fxnl.launcher.logs.LogManager;
import com.fxnl.launcher.storage.StorageManager;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.Map;

public class VersionInstaller {
    public interface ProgressCallback {
        void onProgress(String stage, int current, int total);
    }

    private final Context context;
    private final StorageManager storage;
    private final DownloadManager dm;
    private final LogManager log;
    private volatile boolean cancelled = false;

    public VersionInstaller(Context context) {
        this.context = context.getApplicationContext();
        this.storage = StorageManager.getInstance(context);
        this.dm = DownloadManager.getInstance(context);
        this.log = LogManager.getInstance(context);
    }

    public void cancel() {
        this.cancelled = true;
    }

    public int installVersion(MinecraftVersion version, ProgressCallback cb) throws IOException {
        cancelled = false;
        File verDir = new File(storage.getVersionsDir(), version.id);
        if (!verDir.exists()) verDir.mkdirs();

        // 1. Download Version JSON
        if (cb != null) cb.onProgress("Manifest", 0, 100);
        File jsonFile = new File(verDir, version.id + ".json");
        DownloadTask jsonTask = new DownloadTask("json-" + version.id, version.id + ".json",
                version.url, jsonFile, version.sha1, null);
        if (!dm.downloadBlocking(jsonTask)) {
            throw new IOException("Failed to download version JSON: " + jsonTask.errorMessage);
        }

        JsonObject verObj;
        try (FileReader fr = new FileReader(jsonFile)) {
            verObj = JsonParser.parseReader(fr).getAsJsonObject();
        }

        int requiredJava = 8;
        if (verObj.has("javaVersion")) {
            requiredJava = verObj.getAsJsonObject("javaVersion").get("majorVersion").getAsInt();
        }

        // 2. Download Client JAR
        if (cancelled) throw new IOException("Cancelled");
        JsonObject clientDl = verObj.getAsJsonObject("downloads").getAsJsonObject("client");
        File jarFile = new File(verDir, version.id + ".jar");
        if (cb != null) cb.onProgress("Client JAR", 15, 100);
        DownloadTask jarTask = new DownloadTask("jar-" + version.id, version.id + ".jar",
                clientDl.get("url").getAsString(), jarFile,
                clientDl.has("sha1") ? clientDl.get("sha1").getAsString() : null, null);
        if (!dm.downloadBlocking(jarTask)) {
            throw new IOException("Failed to download client JAR: " + jarTask.errorMessage);
        }

        // 3. Download Libraries
        JsonArray libs = verObj.getAsJsonArray("libraries");
        int totalLibs = libs.size();
        for (int i = 0; i < totalLibs; i++) {
            if (cancelled) throw new IOException("Cancelled");
            JsonObject lib = libs.get(i).getAsJsonObject();
            if (!isLibraryAllowedOnLinux(lib)) continue;

            if (lib.has("downloads")) {
                JsonObject dls = lib.getAsJsonObject("downloads");
                if (dls.has("artifact")) {
                    JsonObject art = dls.getAsJsonObject("artifact");
                    String path = art.get("path").getAsString();
                    String url = art.get("url").getAsString();
                    String sha1 = art.has("sha1") ? art.get("sha1").getAsString() : null;
                    File dest = StorageManager.safeResolveChild(storage.getLibrariesDir(), path);
                    DownloadTask t = new DownloadTask("lib-" + i, dest.getName(), url, dest, sha1, null);
                    if (!dm.downloadBlocking(t)) {
                        log.w("VersionInstaller", "Library failed: " + path);
                    }
                }
            }
            if (cb != null) cb.onProgress("Libraries (" + (i + 1) + "/" + totalLibs + ")", 20 + (i * 40 / Math.max(1, totalLibs)), 100);
        }

        // 4. Download Asset Index & Assets
        if (verObj.has("assetIndex")) {
            JsonObject ai = verObj.getAsJsonObject("assetIndex");
            String aiId = ai.get("id").getAsString();
            File indexesDir = new File(storage.getAssetsDir(), "indexes");
            indexesDir.mkdirs();
            File indexFile = new File(indexesDir, aiId + ".json");
            DownloadTask aiTask = new DownloadTask("ai-" + aiId, "assets-" + aiId + ".json",
                    ai.get("url").getAsString(), indexFile,
                    ai.has("sha1") ? ai.get("sha1").getAsString() : null, null);
            if (dm.downloadBlocking(aiTask)) {
                JsonObject idxObj;
                try (FileReader fr = new FileReader(indexFile)) {
                    idxObj = JsonParser.parseReader(fr).getAsJsonObject();
                }
                JsonObject objects = idxObj.getAsJsonObject("objects");
                int count = 0;
                int totalAssets = objects.size();
                for (Map.Entry<String, JsonElement> entry : objects.entrySet()) {
                    if (cancelled) throw new IOException("Cancelled");
                    JsonObject asset = entry.getValue().getAsJsonObject();
                    String hash = asset.get("hash").getAsString();
                    String prefix = hash.substring(0, 2);
                    String url = "https://resources.download.minecraft.net/" + prefix + "/" + hash;
                    File objFile = new File(new File(storage.getAssetsDir(), "objects/" + prefix), hash);
                    if (!objFile.exists()) {
                        DownloadTask at = new DownloadTask("asset-" + hash, entry.getKey(), url, objFile, hash, null);
                        dm.downloadBlocking(at);
                    }
                    count++;
                    if (cb != null && count % 25 == 0) {
                        cb.onProgress("Assets (" + count + "/" + totalAssets + ")", 60 + (count * 40 / Math.max(1, totalAssets)), 100);
                    }
                }
            }
        }

        if (cb != null) cb.onProgress("Completed", 100, 100);
        log.i("VersionInstaller", "Installed Minecraft " + version.id + " (Java " + requiredJava + ")");
        return requiredJava;
    }

    public static boolean isLibraryAllowedOnLinux(JsonObject lib) {
        if (!lib.has("rules")) return true;
        boolean allow = false;
        for (JsonElement el : lib.getAsJsonArray("rules")) {
            JsonObject rule = el.getAsJsonObject();
            String action = rule.get("action").getAsString();
            boolean applies = true;
            if (rule.has("os")) {
                JsonObject os = rule.getAsJsonObject("os");
                if (os.has("name")) {
                    applies = "linux".equalsIgnoreCase(os.get("name").getAsString());
                }
            }
            if (applies) {
                allow = "allow".equals(action);
            }
        }
        return allow;
    }
}
