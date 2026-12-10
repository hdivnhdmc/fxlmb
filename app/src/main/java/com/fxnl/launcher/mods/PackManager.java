package com.fxnl.launcher.mods;

import android.content.Context;
import com.fxnl.launcher.instances.InstanceManager;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class PackManager {
    public static class PackItem {
        public final File file;
        public final String name;
        public final boolean enabled;

        public PackItem(File file, String name, boolean enabled) {
            this.file = file;
            this.name = name;
            this.enabled = enabled;
        }
    }

    public static List<PackItem> listPacks(Context context, String instanceId, String subDir) {
        File dir = new File(InstanceManager.getInstance(context).getInstanceDir(instanceId), subDir);
        List<PackItem> list = new ArrayList<>();
        File[] files = dir.listFiles();
        if (files == null) return list;
        for (File f : files) {
            String n = f.getName();
            if (n.endsWith(".zip") || n.endsWith(".zip.disabled")) {
                boolean enabled = n.endsWith(".zip");
                list.add(new PackItem(f, n.replace(".zip.disabled", "").replace(".zip", ""), enabled));
            }
        }
        return list;
    }

    public static boolean togglePack(PackItem item) {
        File src = item.file;
        File dst = item.enabled
                ? new File(src.getParentFile(), src.getName() + ".disabled")
                : new File(src.getParentFile(), src.getName().replace(".disabled", ""));
        return src.renameTo(dst);
    }

    public static boolean deletePack(PackItem item) {
        return item.file.delete();
    }
}
