package com.fxnl.launcher.runtime;

import android.content.Context;
import android.os.Build;
import com.fxnl.launcher.storage.StorageManager;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.List;

public class JavaRuntimeManager {
    private static JavaRuntimeManager instance;
    private final StorageManager storage;

    private JavaRuntimeManager(Context context) {
        this.storage = StorageManager.getInstance(context);
    }

    public static synchronized JavaRuntimeManager getInstance(Context context) {
        if (instance == null) {
            instance = new JavaRuntimeManager(context.getApplicationContext());
        }
        return instance;
    }

    public boolean isArm64Supported() {
        for (String abi : Build.SUPPORTED_ABIS) {
            if ("arm64-v8a".equals(abi)) return true;
        }
        return false;
    }

    public List<JavaRuntime> getInstalledRuntimes() {
        List<JavaRuntime> list = new ArrayList<>();
        File dir = storage.getRuntimesDir();
        File[] children = dir.listFiles();
        if (children == null) return list;
        for (File rtDir : children) {
            if (!rtDir.isDirectory()) continue;
            int major = detectMajorVersion(rtDir);
            JavaRuntime rt = new JavaRuntime(
                    rtDir.getName(),
                    "OpenJDK " + (major > 0 ? major : rtDir.getName()) + " (ARM64)",
                    major,
                    "arm64-v8a",
                    rtDir,
                    storage.getTotalDirectorySize(rtDir),
                    verifyRuntimeIntegrity(rtDir)
            );
            list.add(rt);
        }
        return list;
    }

    public JavaRuntime findRuntimeForJavaVersion(int requiredMajor) {
        List<JavaRuntime> all = getInstalledRuntimes();
        for (JavaRuntime rt : all) {
            if (rt.valid && rt.majorVersion == requiredMajor) {
                return rt;
            }
        }
        for (JavaRuntime rt : all) {
            if (rt.valid && rt.majorVersion >= requiredMajor && requiredMajor >= 17) {
                return rt;
            }
        }
        return null;
    }

    public boolean verifyRuntimeIntegrity(File rtDir) {
        return JavaRuntime.findFileRecursive(rtDir, "libjli.so") != null
                || JavaRuntime.findFileRecursive(rtDir, "libjvm.so") != null;
    }

    private int detectMajorVersion(File rtDir) {
        File release = JavaRuntime.findFileRecursive(rtDir, "release");
        if (release != null && release.exists()) {
            try (BufferedReader br = new BufferedReader(new FileReader(release))) {
                String line;
                while ((line = br.readLine()) != null) {
                    if (line.startsWith("JAVA_VERSION=")) {
                        String v = line.substring("JAVA_VERSION=".length()).replace("\"", "").trim();
                        if (v.startsWith("1.8")) return 8;
                        String[] parts = v.split("\\.");
                        return Integer.parseInt(parts[0]);
                    }
                }
            } catch (Exception ignored) {
            }
        }
        String name = rtDir.getName();
        if (name.contains("21")) return 21;
        if (name.contains("17")) return 17;
        if (name.contains("8")) return 8;
        return 0;
    }

    public void deleteRuntime(String id) {
        StorageManager.deleteRecursively(new File(storage.getRuntimesDir(), id));
    }
}
