package com.fxnl.launcher.storage;

import android.content.Context;
import android.os.StatFs;
import java.io.File;
import java.io.IOException;

public class StorageManager {
    private static StorageManager instance;
    private final File rootDir;
    private final File internalRuntimesDir;

    private StorageManager(Context context) {
        File ext = context.getExternalFilesDir(null);
        this.rootDir = (ext != null) ? new File(ext, "fxnl") : new File(context.getFilesDir(), "fxnl");
        this.internalRuntimesDir = new File(context.getFilesDir(), "runtimes");
    }

    public static synchronized StorageManager getInstance(Context context) {
        if (instance == null) {
            instance = new StorageManager(context.getApplicationContext());
        }
        return instance;
    }

    public void ensureBaseDirectories() {
        File[] dirs = {
                getMinecraftDir(), getVersionsDir(), getLibrariesDir(),
                getAssetsDir(), getRuntimesDir(), getInstancesDir(),
                getLogsDir(), getTempDir(), getControlsDir()
        };
        for (File d : dirs) {
            if (!d.exists()) {
                d.mkdirs();
            }
        }
    }

    public File getRootDir() { return rootDir; }
    public File getMinecraftDir() { return new File(rootDir, "minecraft"); }
    public File getVersionsDir() { return new File(getMinecraftDir(), "versions"); }
    public File getLibrariesDir() { return new File(getMinecraftDir(), "libraries"); }
    public File getAssetsDir() { return new File(getMinecraftDir(), "assets"); }
    public File getRuntimesDir() { return internalRuntimesDir; }
    public File getInstancesDir() { return new File(rootDir, "instances"); }
    public File getLogsDir() { return new File(rootDir, "logs"); }
    public File getTempDir() { return new File(rootDir, "temp"); }
    public File getControlsDir() { return new File(rootDir, "controls"); }

    public long getAvailableBytes() {
        try {
            StatFs stat = new StatFs(rootDir.getAbsolutePath());
            return stat.getAvailableBytes();
        } catch (Exception e) {
            return 0L;
        }
    }

    public long getTotalDirectorySize(File dir) {
        if (dir == null || !dir.exists()) return 0L;
        if (dir.isFile()) return dir.length();
        long total = 0L;
        File[] children = dir.listFiles();
        if (children != null) {
            for (File c : children) {
                total += getTotalDirectorySize(c);
            }
        }
        return total;
    }

    public long clearTempFiles() {
        long freed = getTotalDirectorySize(getTempDir());
        deleteRecursively(getTempDir());
        getTempDir().mkdirs();
        return freed;
    }

    public static void deleteRecursively(File target) {
        if (target == null || !target.exists()) return;
        if (target.isDirectory()) {
            File[] files = target.listFiles();
            if (files != null) {
                for (File f : files) {
                    deleteRecursively(f);
                }
            }
        }
        target.delete();
    }

    public static File safeResolveChild(File parent, String relativePath) throws IOException {
        File resolved = new File(parent, relativePath);
        String canonicalParent = parent.getCanonicalPath();
        String canonicalChild = resolved.getCanonicalPath();
        if (!canonicalChild.startsWith(canonicalParent + File.separator) && !canonicalChild.equals(canonicalParent)) {
            throw new IOException("Blocked path traversal attempt: " + relativePath);
        }
        return resolved;
    }

    public static String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        int exp = (int) (Math.log(bytes) / Math.log(1024));
        String pre = "KMGTPE".charAt(exp - 1) + "";
        return String.format(java.util.Locale.US, "%.1f %sB", bytes / Math.pow(1024, exp), pre);
    }
}
