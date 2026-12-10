package com.fxnl.launcher.nativebridge;

import android.view.Surface;

public class NativeEngine {
    private static boolean libraryLoaded = false;
    private static String loadError = null;

    static {
        try {
            System.loadLibrary("fxnl_bridge");
            libraryLoaded = true;
        } catch (UnsatisfiedLinkError e) {
            libraryLoaded = false;
            loadError = e.getMessage();
        }
    }

    public static boolean isNativeBridgeLoaded() {
        return libraryLoaded;
    }

    public static String getLoadError() {
        return loadError;
    }

    public static native boolean nativeInit(String runtimeDir, String rendererLib);
    public static native void nativeSetEnv(String key, String value);
    public static native void nativeSetSurface(Surface surface, int width, int height);
    public static native int nativeLaunchJvm(String libJliPath, String[] args, String workDir);
    public static native void nativeSendKey(int keyCode, char keyChar, boolean isDown, int mods);
    public static native void nativeSendMouseButton(int button, boolean isDown);
    public static native void nativeSendCursorPos(double x, double y);
    public static native void nativeShutdown();
}
