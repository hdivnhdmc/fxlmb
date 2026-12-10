package com.fxnl.launcher.mods;

import android.content.Context;
import com.fxnl.launcher.downloads.DownloadManager;
import com.fxnl.launcher.downloads.DownloadTask;
import com.fxnl.launcher.instances.InstanceConfig;
import com.fxnl.launcher.instances.InstanceManager;
import com.fxnl.launcher.storage.StorageManager;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class ModpackManager {
    public interface ImportCallback {
        void onStatus(String message, int progress, int max);
    }

    public static InstanceConfig importModpackArchive(Context context, File archiveFile, ImportCallback cb) throws IOException {
        try (ZipFile zf = new ZipFile(archiveFile)) {
            ZipEntry mrpackEntry = zf.getEntry("modrinth.index.json");
            if (mrpackEntry != null) {
                return importModrinthMrpack(context, zf, mrpackEntry, cb);
            }
            ZipEntry cfEntry = zf.getEntry("manifest.json");
            if (cfEntry != null) {
                return importCurseForgeManifest(context, zf, cfEntry, cb);
            }
            throw new IOException("Archive is neither a valid .mrpack nor a CurseForge modpack ZIP.");
        }
    }

    private static InstanceConfig importModrinthMrpack(Context context, ZipFile zf, ZipEntry indexEntry, ImportCallback cb) throws IOException {
        JsonObject index = JsonParser.parseReader(new InputStreamReader(zf.getInputStream(indexEntry))).getAsJsonObject();
        String name = index.has("name") ? index.get("name").getAsString() : "Modrinth Modpack";
        JsonObject deps = index.getAsJsonObject("dependencies");
        String mcVersion = deps.has("minecraft") ? deps.get("minecraft").getAsString() : "1.20.4";
        String loader = "vanilla";
        String loaderVer = "";
        if (deps.has("fabric-loader")) {
            loader = "fabric";
            loaderVer = deps.get("fabric-loader").getAsString();
        } else if (deps.has("forge")) {
            loader = "forge";
            loaderVer = deps.get("forge").getAsString();
        }

        InstanceConfig instance = InstanceManager.getInstance(context).createInstance(name, mcVersion, 17, loader, loaderVer);
        File instanceDir = InstanceManager.getInstance(context).getInstanceDir(instance.id);

        JsonArray files = index.getAsJsonArray("files");
        int total = files.size();
        for (int i = 0; i < total; i++) {
            JsonObject f = files.get(i).getAsJsonObject();
            String path = f.get("path").getAsString();
            JsonArray downloads = f.getAsJsonArray("downloads");
            if (downloads != null && downloads.size() > 0) {
                String url = downloads.get(0).getAsString();
                String sha1 = f.has("hashes") && f.getAsJsonObject("hashes").has("sha1")
                        ? f.getAsJsonObject("hashes").get("sha1").getAsString() : null;
                File dest = StorageManager.safeResolveChild(instanceDir, path);
                DownloadManager.getInstance(context).downloadBlocking(
                        new DownloadTask("mr-" + i, dest.getName(), url, dest, sha1, null));
            }
            if (cb != null) cb.onStatus("Downloading modpack files (" + (i + 1) + "/" + total + ")", i + 1, total);
        }

        extractOverrides(zf, "overrides/", instanceDir);
        return instance;
    }

    private static InstanceConfig importCurseForgeManifest(Context context, ZipFile zf, ZipEntry cfEntry, ImportCallback cb) throws IOException {
        JsonObject manifest = JsonParser.parseReader(new InputStreamReader(zf.getInputStream(cfEntry))).getAsJsonObject();
        String name = manifest.has("name") ? manifest.get("name").getAsString() : "CurseForge Modpack";
        JsonObject mc = manifest.getAsJsonObject("minecraft");
        String mcVersion = mc.get("version").getAsString();
        InstanceConfig instance = InstanceManager.getInstance(context).createInstance(name, mcVersion, 17, "forge", "");
        File instanceDir = InstanceManager.getInstance(context).getInstanceDir(instance.id);
        extractOverrides(zf, "overrides/", instanceDir);
        if (cb != null) cb.onStatus("Extracted CurseForge overrides", 100, 100);
        return instance;
    }

    private static void extractOverrides(ZipFile zf, String prefix, File destRoot) throws IOException {
        Enumeration<? extends ZipEntry> entries = zf.entries();
        byte[] buf = new byte[8192];
        while (entries.hasMoreElements()) {
            ZipEntry e = entries.nextElement();
            if (!e.getName().startsWith(prefix)) continue;
            String rel = e.getName().substring(prefix.length());
            if (rel.isEmpty()) continue;
            File out = StorageManager.safeResolveChild(destRoot, rel);
            if (e.isDirectory()) {
                out.mkdirs();
            } else {
                if (out.getParentFile() != null) out.getParentFile().mkdirs();
                try (InputStream in = zf.getInputStream(e); FileOutputStream fos = new FileOutputStream(out)) {
                    int n;
                    while ((n = in.read(buf)) != -1) fos.write(buf, 0, n);
                }
            }
        }
    }
}
