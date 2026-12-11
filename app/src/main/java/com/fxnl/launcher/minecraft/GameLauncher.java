package com.fxnl.launcher.minecraft;

import android.content.Context;
import com.fxnl.launcher.auth.AccountManager;
import com.fxnl.launcher.auth.MinecraftAccount;
import com.fxnl.launcher.graphics.RendererManager;
import com.fxnl.launcher.instances.InstanceConfig;
import com.fxnl.launcher.instances.InstanceManager;
import com.fxnl.launcher.logs.ErrorReporter;
import com.fxnl.launcher.logs.LogManager;
import com.fxnl.launcher.nativebridge.NativeEngine;
import com.fxnl.launcher.runtime.JavaRuntime;
import com.fxnl.launcher.runtime.JavaRuntimeManager;
import com.fxnl.launcher.settings.SettingsManager;
import com.fxnl.launcher.storage.StorageManager;
import java.io.File;

public class GameLauncher {
    public static ErrorReporter.LauncherError validateBeforeLaunch(Context context, InstanceConfig instance) {
        if (instance == null) {
            return new ErrorReporter.LauncherError(ErrorReporter.Category.CONFIG,
                    "No instance selected", "Please select or create a Minecraft installation.",
                    "", "Open Installations and select an instance.", false);
        }
        if (!VersionManager.getInstance(context).isVersionInstalled(instance.mcVersion)) {
            return new ErrorReporter.LauncherError(ErrorReporter.Category.CONFIG,
                    "Minecraft " + instance.mcVersion + " not installed",
                    "The selected Minecraft version files are missing.",
                    "", "Download Minecraft " + instance.mcVersion + " from the Versions screen.", true);
        }
        MinecraftAccount acc = AccountManager.getInstance(context).getActiveAccount();
        if (acc == null) {
            return new ErrorReporter.LauncherError(ErrorReporter.Category.AUTH,
                    "No active account", "You must sign in with Microsoft or create a demo profile.",
                    "", "Open Accounts to sign in.", false);
        }
        JavaRuntime rt = JavaRuntimeManager.getInstance(context).findRuntimeForJavaVersion(instance.javaVersion);
        if (rt == null || !rt.valid) {
            return new ErrorReporter.LauncherError(ErrorReporter.Category.RUNTIME,
                    "Missing Java " + instance.javaVersion + " Runtime",
                    "Minecraft " + instance.mcVersion + " requires ARM64 OpenJDK " + instance.javaVersion + ".",
                    "", "Install Java " + instance.javaVersion + " in Settings -> Java Runtimes.", true);
        }
        if (StorageManager.getInstance(context).getAvailableBytes() < 256L * 1024L * 1024L) {
            return new ErrorReporter.LauncherError(ErrorReporter.Category.STORAGE,
                    "Insufficient storage", "At least 256 MB of free space is required to launch.",
                    "", "Clear temporary files in Storage Settings.", false);
        }
        if (!NativeEngine.isNativeBridgeLoaded()) {
            return new ErrorReporter.LauncherError(ErrorReporter.Category.RUNTIME,
                    "Native bridge unavailable",
                    "libfxnl_bridge.so could not be loaded on this ABI.",
                    String.valueOf(NativeEngine.getLoadError()),
                    "Build with Android NDK (arm64-v8a) or use a full APK build.", false);
        }
        return null;
    }

    public static int launchBlocking(Context context, InstanceConfig instance, int width, int height) throws Exception {
        LogManager log = LogManager.getInstance(context);
        MinecraftAccount account = AccountManager.getInstance(context).ensureValidSession(
                AccountManager.getInstance(context).getActiveAccount());
        JavaRuntime runtime = JavaRuntimeManager.getInstance(context).findRuntimeForJavaVersion(instance.javaVersion);
        RendererManager.RendererInfo renderer = RendererManager.getInstance(context).resolveBestOrFallback(instance.rendererId);
        File gameDir = InstanceManager.getInstance(context).getInstanceDir(instance.id);

        String nativeDir = context.getApplicationInfo().nativeLibraryDir;
        StringBuilder ldPath = new StringBuilder();
        collectLibDirs(runtime.rootDir, ldPath);
        ldPath.append(nativeDir).append(":/system/lib64:/vendor/lib64");
        NativeEngine.nativeSetEnv("LD_LIBRARY_PATH", ldPath.toString());
        NativeEngine.nativeSetEnv("HOME", gameDir.getAbsolutePath());
        NativeEngine.nativeSetEnv("JAVA_HOME", runtime.rootDir.getAbsolutePath());
        NativeEngine.nativeSetEnv("TMPDIR", StorageManager.getInstance(context).getTempDir().getAbsolutePath());
        NativeEngine.nativeSetEnv("FXNL_LOG_FILE", log.getLogFile().getAbsolutePath());
        NativeEngine.nativeSetEnv("FXNL_RENDERER", renderer.id);
        NativeEngine.nativeSetEnv("LIBGL_ES", "2");
        NativeEngine.nativeSetEnv("AWTSTUB_WIDTH", String.valueOf(width));
        NativeEngine.nativeSetEnv("AWTSTUB_HEIGHT", String.valueOf(height));

        String rendererPath = context.getApplicationInfo().nativeLibraryDir + "/" + renderer.libName;
        if (!new File(rendererPath).exists()) {
            rendererPath = "";
            log.w("GameLauncher", "Renderer binary not bundled: " + renderer.libName);
        }

        NativeEngine.nativeInit(runtime.rootDir.getAbsolutePath(), rendererPath);

        String[] args = GameArguments.buildLaunchArgs(context, instance, account, runtime, width, height);
        log.i("GameLauncher", "Launching " + instance.mcVersion + " with renderer=" + renderer.id + " RAM=" + instance.ramMb + "MB");
        String[] argsCheck = args;
        log.i("GameLauncher", "Built args count=" + argsCheck.length + " jli=" + runtime.getLibJliFile().getAbsolutePath());

        instance.lastPlayedMs = System.currentTimeMillis();
        InstanceManager.getInstance(context).saveInstance(instance);

        int exitCode = NativeEngine.nativeLaunchJvm(runtime.getLibJliFile().getAbsolutePath(), args, gameDir.getAbsolutePath());
        log.i("GameLauncher", "JVM exited with code " + exitCode);
        return exitCode;
    }

    private static void collectLibDirs(File dir, StringBuilder sb) {
        if (dir == null || !dir.isDirectory()) return;
        File[] files = dir.listFiles();
        if (files == null) return;
        boolean hasSo = false;
        for (File f : files) {
            if (f.isFile() && f.getName().endsWith(".so")) {
                hasSo = true;
            } else if (f.isDirectory()) {
                collectLibDirs(f, sb);
            }
        }
        if (hasSo) {
            sb.append(dir.getAbsolutePath()).append(":");
        }
    }
}