package com.fxnl.launcher.settings;

import android.app.ActivityManager;
import android.content.Context;
import android.content.SharedPreferences;

public class SettingsManager {
    private static final String PREFS_NAME = "fxnl_settings";

    public static final int THEME_DARK = 1;
    public static final int THEME_LIGHT = 2;
    public static final int THEME_SYSTEM = 0;

    public static final int PRESET_LOW = 0;
    public static final int PRESET_BALANCED = 1;
    public static final int PRESET_HIGH = 2;

    private static SettingsManager instance;
    private final SharedPreferences prefs;
    private final Context context;

    private SettingsManager(Context context) {
        this.context = context.getApplicationContext();
        this.prefs = this.context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static synchronized SettingsManager getInstance(Context context) {
        if (instance == null) {
            instance = new SettingsManager(context);
        }
        return instance;
    }

    public boolean isFirstRunCompleted() {
        return prefs.getBoolean("first_run_done", false);
    }

    public void setFirstRunCompleted(boolean done) {
        prefs.edit().putBoolean("first_run_done", done).apply();
    }

    public String getLanguageCode() {
        return prefs.getString("language_code", "ar");
    }

    public void setLanguageCode(String code) {
        prefs.edit().putString("language_code", code).apply();
    }

    public int getThemeMode() {
        return prefs.getInt("theme_mode", THEME_DARK);
    }

    public void setThemeMode(int mode) {
        prefs.edit().putInt("theme_mode", mode).apply();
    }

    public int getTotalDeviceRamMb() {
        ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        if (am != null) {
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            return (int) (mi.totalMem / (1024L * 1024L));
        }
        return 4096;
    }

    public int getSafeMaxRamMb() {
        int total = getTotalDeviceRamMb();
        // Never allocate more than 65% of physical RAM or leave < 1200 MB for Android OS
        int byPercent = (int) (total * 0.65f);
        int byReserve = Math.max(512, total - 1200);
        return Math.max(768, Math.min(byPercent, byReserve));
    }

    public int getRecommendedRamMb() {
        int safeMax = getSafeMaxRamMb();
        return Math.min(safeMax, Math.max(1024, safeMax / 2 + 512));
    }

    public int getRamAllocationMb() {
        int val = prefs.getInt("ram_mb", getRecommendedRamMb());
        return Math.max(512, Math.min(val, getSafeMaxRamMb()));
    }

    public void setRamAllocationMb(int mb) {
        int clamped = Math.max(512, Math.min(mb, getSafeMaxRamMb()));
        prefs.edit().putInt("ram_mb", clamped).apply();
    }

    public String getSelectedRendererId() {
        return prefs.getString("renderer_id", "gl4es");
    }

    public void setSelectedRendererId(String id) {
        prefs.edit().putString("renderer_id", id).apply();
    }

    public String getSelectedInstanceId() {
        return prefs.getString("selected_instance_id", "default");
    }

    public void setSelectedInstanceId(String id) {
        prefs.edit().putString("selected_instance_id", id).apply();
    }

    public int getResolutionScale() {
        return prefs.getInt("resolution_scale", 100);
    }

    public void setResolutionScale(int pct) {
        prefs.edit().putInt("resolution_scale", Math.max(25, Math.min(100, pct))).apply();
    }

    public int getFpsLimit() {
        return prefs.getInt("fps_limit", 60);
    }

    public void setFpsLimit(int fps) {
        prefs.edit().putInt("fps_limit", fps).apply();
    }

    public boolean isVsyncEnabled() {
        return prefs.getBoolean("vsync", true);
    }

    public void setVsyncEnabled(boolean enabled) {
        prefs.edit().putBoolean("vsync", enabled).apply();
    }

    public int getPerformancePreset() {
        return prefs.getInt("perf_preset", PRESET_BALANCED);
    }

    public void setPerformancePreset(int preset) {
        prefs.edit().putInt("perf_preset", preset).apply();
        if (preset == PRESET_LOW) {
            setResolutionScale(70);
            setFpsLimit(30);
        } else if (preset == PRESET_BALANCED) {
            setResolutionScale(85);
            setFpsLimit(60);
        } else {
            setResolutionScale(100);
            setFpsLimit(120);
        }
    }

    public String getCustomJvmArgs() {
        return prefs.getString("custom_jvm_args", "-XX:+UseG1GC -XX:+UnlockExperimentalVMOptions");
    }

    public void setCustomJvmArgs(String args) {
        prefs.edit().putString("custom_jvm_args", args == null ? "" : args).apply();
    }
}
