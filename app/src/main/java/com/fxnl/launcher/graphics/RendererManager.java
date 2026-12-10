package com.fxnl.launcher.graphics;

import android.content.Context;
import android.content.pm.PackageManager;
import android.opengl.GLES20;
import android.os.Build;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class RendererManager {
    public static class RendererInfo {
        public final String id;
        public final String name;
        public final String libName;
        public final String description;
        public final String compatibilityNote;
        public final boolean supportedOnDevice;
        public final boolean supportsShaders;

        public RendererInfo(String id, String name, String libName, String description,
                            String compatibilityNote, boolean supportedOnDevice, boolean supportsShaders) {
            this.id = id;
            this.name = name;
            this.libName = libName;
            this.description = description;
            this.compatibilityNote = compatibilityNote;
            this.supportedOnDevice = supportedOnDevice;
            this.supportsShaders = supportsShaders;
        }
    }

    private static RendererManager instance;
    private final Context context;

    private RendererManager(Context context) {
        this.context = context.getApplicationContext();
    }

    public static synchronized RendererManager getInstance(Context context) {
        if (instance == null) {
            instance = new RendererManager(context);
        }
        return instance;
    }

    public List<RendererInfo> getAvailableRenderers() {
        List<RendererInfo> list = new ArrayList<>();
        String nativeDir = context.getApplicationInfo().nativeLibraryDir;
        boolean hasVulkan = context.getPackageManager().hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_VERSION);
        int api = Build.VERSION.SDK_INT;

        boolean gl4esPresent = new File(nativeDir, "libgl4es_114.so").exists();
        list.add(new RendererInfo(
                "gl4es",
                "Holy GL4ES (OpenGL 2.1/3.x -> GLES)",
                "libgl4es_114.so",
                "Stable OpenGL-to-GLES2/3 translator for almost all Android GPUs.",
                gl4esPresent ? "Compatible (Android 8.0+, GLES 2.0+)" : "Requires libgl4es_114.so in jniLibs/arm64-v8a",
                true,
                false
        ));

        boolean ltwPresent = new File(nativeDir, "libltw.so").exists();
        list.add(new RendererInfo(
                "ltw",
                "LTW (Large Thin Wrapper)",
                "libltw.so",
                "Modern OpenGL 3.x/4.x wrapper with improved shader and mod support.",
                (api >= 26 && ltwPresent) ? "Compatible (GLES 3.1+)" : "Requires GLES 3.1+ and libltw.so",
                api >= 26 && ltwPresent,
                true
        ));

        boolean anglePresent = new File(nativeDir, "libEGL_angle.so").exists();
        list.add(new RendererInfo(
                "angle",
                "ANGLE (Vulkan/GLES Backend)",
                "libEGL_angle.so",
                "Google ANGLE translation layer.",
                (hasVulkan && anglePresent) ? "Compatible (Vulkan 1.1+)" : "Unavailable on this device/build",
                hasVulkan && anglePresent,
                false
        ));

        boolean zinkPresent = new File(nativeDir, "libOSMesa.so").exists() || new File(nativeDir, "libzink_dri.so").exists();
        list.add(new RendererInfo(
                "zink",
                "Mesa Zink + Turnip/Freedreno",
                "libOSMesa.so",
                "Desktop-grade OpenGL 4.6 over Vulkan (Adreno Turnip / Mali).",
                (hasVulkan && zinkPresent) ? "Compatible (Vulkan 1.1+)" : "Requires Vulkan + Mesa/Turnip libs",
                hasVulkan && zinkPresent,
                true
        ));

        return list;
    }

    public RendererInfo resolveBestOrFallback(String requestedId) {
        List<RendererInfo> all = getAvailableRenderers();
        for (RendererInfo r : all) {
            if (r.id.equals(requestedId) && r.supportedOnDevice) {
                return r;
            }
        }
        return all.get(0); // Safe fallback to GL4ES
    }
}
