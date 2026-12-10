package com.fxnl.launcher.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.RadioButton;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.fxnl.launcher.R;
import com.fxnl.launcher.app.FXNLApplication;
import com.fxnl.launcher.settings.SettingsManager;
import com.fxnl.launcher.storage.StorageManager;

public class WelcomeActivity extends AppCompatActivity {
    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(FXNLApplication.applyLocale(newBase,
                SettingsManager.getInstance(newBase).getLanguageCode()));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SettingsManager settings = SettingsManager.getInstance(this);
        if (settings.isFirstRunCompleted()) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_welcome);

        RadioButton rbAr = findViewById(R.id.rb_ar);
        RadioButton rbEn = findViewById(R.id.rb_en);
        rbAr.setChecked("ar".equals(settings.getLanguageCode()));
        rbEn.setChecked("en".equals(settings.getLanguageCode()));

        TextView tvStorage = findViewById(R.id.tv_welcome_storage);
        StorageManager sm = StorageManager.getInstance(this);
        tvStorage.setText("Storage: " + sm.getRootDir().getAbsolutePath()
                + "\nAvailable: " + StorageManager.formatBytes(sm.getAvailableBytes())
                + "\nRAM Limit: " + settings.getSafeMaxRamMb() + " MB");

        findViewById(R.id.btn_welcome_continue).setOnClickListener(v -> {
            settings.setLanguageCode(rbAr.isChecked() ? "ar" : "en");
            settings.setFirstRunCompleted(true);
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });
    }
}
