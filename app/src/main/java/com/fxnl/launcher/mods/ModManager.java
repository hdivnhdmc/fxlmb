package com.fxnl.launcher.mods;

import android.content.Context;
import com.fxnl.launcher.instances.InstanceManager;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class ModManager {
    public static class ModItem {
        public final File file;
        public final String modId;
        public final String name;
        public final String version;
        public final boolean enabled;
        public String warning;

        public ModItem(File file, String modId, String name, String version, boolean enabled) {
            this.file = file;
            this.modId = modId;
            this.name = name;
            this.version = version;
            this.enabled = enabled;
        }
    }

    public static List<ModItem> listMods(Context context, String instanceId) {
        File modsDir = new File(InstanceManager.getInstance(context).getInstanceDir(instanceId), "mods");
        List<ModItem> list = new ArrayList<>();
        Map<String, Integer> idCounts = new HashMap<>();
        File[] files = modsDir.listFiles();
        if (files == null) return list;

        for (File f : files) {
            if (!f.isFile()) continue;
            String n = f.getName();
            if (!n.endsWith(".jar") && !n.endsWith(".jar.disabled")) continue;
            boolean enabled = n.endsWith(".jar");
            ModItem item = inspectJar(f, enabled);
            list.add(item);
            idCounts.put(item.modId, idCounts.getOrDefault(item.modId, 0) + 1);
        }

        for (ModItem item : list) {
            if (idCounts.getOrDefault(item.modId, 0) > 1) {
                item.warning = "Duplicate mod ID detected: " + item.modId;
            }
        }
        return list;
    }

    private static ModItem inspectJar(File jar, boolean enabled) {
        String modId = jar.getName();
        String name = jar.getName().replace(".jar.disabled", "").replace(".jar", "");
        String version = "unknown";
        try (ZipFile zf = new ZipFile(jar)) {
            ZipEntry fabric = zf.getEntry("fabric.mod.json");
            if (fabric != null) {
                JsonObject obj = JsonParser.parseReader(new InputStreamReader(zf.getInputStream(fabric))).getAsJsonObject();
                if (obj.has("id")) modId = obj.get("id").getAsString();
                if (obj.has("name")) name = obj.get("name").getAsString();
                if (obj.has("version")) version = obj.get("version").getAsString();
            } else {
                ZipEntry forge = zf.getEntry("META-INF/mods.toml");
                if (forge != null) {
                    name = name + " (Forge)";
                }
            }
        } catch (Exception ignored) {
        }
        return new ModItem(jar, modId, name, version, enabled);
    }

    public static boolean toggleMod(ModItem item) {
        File src = item.file;
        File dst;
        if (item.enabled) {
            dst = new File(src.getParentFile(), src.getName() + ".disabled");
        } else {
            dst = new File(src.getParentFile(), src.getName().replace(".disabled", ""));
        }
        return src.renameTo(dst);
    }

    public static boolean deleteMod(ModItem item) {
        return item.file.delete();
    }
}
