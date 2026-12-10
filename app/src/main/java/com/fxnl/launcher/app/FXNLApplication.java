package com.fxnl.launcher.app;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.res.Configuration;
import android.os.Build;
import androidx.appcompat.app.AppCompatDelegate;
import com.fxnl.launcher.downloads.DownloadManager;
import com.fxnl.launcher.logs.LogManager;
import com.fxnl.launcher.settings.SettingsManager;
import com.fxnl.launcher.storage.StorageManager;
import java.util.Locale;

public class FXNLApplication extends Application {
    public static final String CHANNEL_DOWNLOADS = "fxnl_downloads";
    private static FXNLApplication instance;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;

        SettingsManager settings = SettingsManager.getInstance(this);
        applyTheme(settings.getThemeMode());
        applyLocale(this, settings.getLanguageCode());

        StorageManager.getInstance(this).ensureBaseDirectories();
        LogManager.getInstance(this).init();
        DownloadManager.getInstance(this);
        createNotificationChannels();

        LogManager.getInstance(this).i("FXNL", "FXNL Launcher initialized (ARM64 / Android " + Build.VERSION.SDK_INT + ")");
    }

    public static FXNLApplication getInstance() {
        return instance;
    }

    public static void applyTheme(int themeMode) {
        if (themeMode == SettingsManager.THEME_LIGHT) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        } else if (themeMode == SettingsManager.THEME_DARK) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        }
    }

    public static Context applyLocale(Context context, String langCode) {
        Locale locale = new Locale(langCode);
        Locale.setDefault(locale);
        Configuration config = new Configuration(context.getResources().getConfiguration());
        config.setLocale(locale);
        config.setLayoutDirection(locale);
        return context.createConfigurationContext(config);
    }

    private void createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_DOWNLOADS,
                    "FXNL Downloads",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("Minecraft versions, runtimes, and modpack downloads");
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }
}
