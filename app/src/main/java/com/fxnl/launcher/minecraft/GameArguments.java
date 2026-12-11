package com.fxnl.launcher.minecraft;

import android.content.Context;
import com.fxnl.launcher.auth.MinecraftAccount;
import com.fxnl.launcher.instances.InstanceConfig;
import com.fxnl.launcher.instances.InstanceManager;
import com.fxnl.launcher.runtime.JavaRuntime;
import com.fxnl.launcher.storage.StorageManager;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class GameArguments {
    public static String[] buildLaunchArgs(Context context, InstanceConfig instance,
                                           MinecraftAccount account, JavaRuntime runtime,
                                           int width, int height) throws Exception {
        StorageManager storage = StorageManager.getInstance(context);
        File gameDir = InstanceManager.getInstance(context).getInstanceDir(instance.id);
        File verDir = new File(storage.getVersionsDir(), instance.mcVersion);
        File jsonFile = new File(verDir, instance.mcVersion + ".json");
        File clientJar = new File(verDir, instance.mcVersion + ".jar");

        JsonObject verObj;
        try (FileReader fr = new FileReader(jsonFile)) {
            verObj = JsonParser.parseReader(fr).getAsJsonObject();
        }

        // Build classpath
        StringBuilder cp = new StringBuilder();
        JsonArray libs = verObj.getAsJsonArray("libraries");
        for (JsonElement el : libs) {
            JsonObject lib = el.getAsJsonObject();
            if (!VersionInstaller.isLibraryAllowedOnLinux(lib)) continue;
            if (lib.has("downloads") && lib.getAsJsonObject("downloads").has("artifact")) {
                String path = lib.getAsJsonObject("downloads").getAsJsonObject("artifact").get("path").getAsString();
                File f = new File(storage.getLibrariesDir(), path);
                if (f.exists()) {
                    if (cp.length() > 0) cp.append(":");
                    cp.append(f.getAbsolutePath());
                }
            }
        }
        if (cp.length() > 0) cp.append(":");
        cp.append(clientJar.getAbsolutePath());

        String mainClass = verObj.has("mainClass") ? verObj.get("mainClass").getAsString() : "net.minecraft.client.main.Main";
        String assetIndex = verObj.has("assets") ? verObj.get("assets").getAsString() : "legacy";

        List<String> args = new ArrayList<>();
        args.add(new File(runtime.rootDir, "bin/java").getAbsolutePath());
        args.add("-Xms" + Math.min(512, instance.ramMb) + "M");
        args.add("-Xmx" + instance.ramMb + "M");
        args.add("-Duser.home=" + gameDir.getAbsolutePath());
        args.add("-Djava.io.tmpdir=" + storage.getTempDir().getAbsolutePath());
        args.add("-Dorg.lwjgl.opengl.libname=libgl4es_114.so");
        args.add("-Dorg.lwjgl.librarypath=" + context.getApplicationInfo().nativeLibraryDir);
        args.add("-Djava.library.path=" + context.getApplicationInfo().nativeLibraryDir);

        if (instance.jvmArgs != null && !instance.jvmArgs.trim().isEmpty()) {
            args.addAll(Arrays.asList(instance.jvmArgs.trim().split("\\s+")));
        }

        args.add("-cp");
        args.add(cp.toString());
        args.add(mainClass);

        args.add("--username");
        args.add(account.username);
        args.add("--version");
        args.add(instance.mcVersion);
        args.add("--gameDir");
        args.add(gameDir.getAbsolutePath());
        args.add("--assetsDir");
        args.add(storage.getAssetsDir().getAbsolutePath());
        args.add("--assetIndex");
        args.add(assetIndex);
        args.add("--uuid");
        args.add(account.uuid);
        args.add("--accessToken");
        args.add(account.accessToken);
        args.add("--userType");
        args.add("msa".equals(account.accountType) ? "msa" : "legacy");
        args.add("--width");
        args.add(String.valueOf(width));
        args.add("--height");
        args.add(String.valueOf(height));

        return args.toArray(new String[0]);
    }
}
