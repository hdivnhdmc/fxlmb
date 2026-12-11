package com.fxnl.launcher.ui;

import android.os.Build;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.fxnl.launcher.R;
import com.fxnl.launcher.controls.InputManager;
import com.fxnl.launcher.instances.InstanceConfig;
import com.fxnl.launcher.instances.InstanceManager;
import com.fxnl.launcher.logs.LogManager;
import com.fxnl.launcher.minecraft.GameLauncher;
import com.fxnl.launcher.nativebridge.NativeEngine;
import com.fxnl.launcher.settings.SettingsManager;
import java.util.concurrent.Executors;

public class GameActivity extends AppCompatActivity implements SurfaceHolder.Callback {
    private SurfaceView surfaceView;
    private TextView tvStatus;
    private volatile boolean launched = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game);
        surfaceView = findViewById(R.id.game_surface);
        tvStatus = findViewById(R.id.tv_game_status);
        surfaceView.getHolder().addCallback(this);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            surfaceView.setOnCapturedPointerListener((view, event) -> InputManager.handleGenericMotionEvent(event));
        }
    }

    @Override
    public void surfaceCreated(@NonNull SurfaceHolder holder) {
        int scale = SettingsManager.getInstance(this).getResolutionScale();
        int w = Math.max(320, (surfaceView.getWidth() * scale) / 100);
        int h = Math.max(240, (surfaceView.getHeight() * scale) / 100);
        NativeEngine.nativeSetSurface(holder.getSurface(), w, h);

        if (!launched) {
            launched = true;
            tvStatus.setText("Starting Minecraft JVM...");
            InstanceConfig ic = InstanceManager.getInstance(this).getSelectedInstance();
            Executors.newSingleThreadExecutor().execute(() -> {
                try {
                    int code = GameLauncher.launchBlocking(this, ic, w, h);
                    runOnUiThread(() -> {
                        tvStatus.setVisibility(View.VISIBLE);
                        tvStatus.setText("JVM exited with code " + code + " (check Logs for details)");
                    });
                } catch (Exception e) {
                    LogManager.getInstance(this).e("GameActivity", "Launch failed", e);
                    runOnUiThread(() -> {
                        tvStatus.setVisibility(View.VISIBLE);
                        tvStatus.setText("Launch failed: " + e.getMessage());
                    });
                }
            });
        }
    }

    @Override
    public void surfaceChanged(@NonNull SurfaceHolder holder, int format, int width, int height) {
        NativeEngine.nativeSetSurface(holder.getSurface(), width, height);
    }

    @Override
    public void surfaceDestroyed(@NonNull SurfaceHolder holder) {
        NativeEngine.nativeSetSurface(null, 0, 0);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (InputManager.handleKeyEvent(keyCode, event)) return true;
        return super.onKeyDown(keyCode, event);
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (InputManager.handleKeyEvent(keyCode, event)) return true;
        return super.onKeyUp(keyCode, event);
    }

    @Override
    public boolean onGenericMotionEvent(MotionEvent event) {
        if (InputManager.handleGenericMotionEvent(event)) return true;
        return super.onGenericMotionEvent(event);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        NativeEngine.nativeShutdown();
    }
}
