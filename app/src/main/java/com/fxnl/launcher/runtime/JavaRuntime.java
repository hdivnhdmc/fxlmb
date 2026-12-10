package com.fxnl.launcher.runtime;

import java.io.File;

public class JavaRuntime {
    public final String id;
    public final String name;
    public final int majorVersion;
    public final String arch;
    public final File rootDir;
    public final long sizeBytes;
    public final boolean valid;

    public JavaRuntime(String id, String name, int majorVersion, String arch,
                       File rootDir, long sizeBytes, boolean valid) {
        this.id = id;
        this.name = name;
        this.majorVersion = majorVersion;
        this.arch = arch;
        this.rootDir = rootDir;
        this.sizeBytes = sizeBytes;
        this.valid = valid;
    }

    public File getLibJliFile() {
        File found = findFileRecursive(rootDir, "libjli.so");
        if (found != null) return found;
        return new File(rootDir, "lib/libjli.so");
    }

    public static File findFileRecursive(File dir, String targetName) {
        if (dir == null || !dir.exists()) return null;
        File[] files = dir.listFiles();
        if (files == null) return null;
        for (File f : files) {
            if (f.isFile() && f.getName().equals(targetName)) return f;
            if (f.isDirectory()) {
                File sub = findFileRecursive(f, targetName);
                if (sub != null) return sub;
            }
        }
        return null;
    }
}
