package com.fxnl.launcher.controls;

import android.content.Context;
import com.fxnl.launcher.storage.StorageManager;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;

public class TouchControlManager {
    private static TouchControlManager instance;
    private final File layoutFile;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private ControlLayout currentLayout;

    private TouchControlManager(Context context) {
        this.layoutFile = new File(StorageManager.getInstance(context).getControlsDir(), "default_layout.json");
        load();
    }

    public static synchronized TouchControlManager getInstance(Context context) {
        if (instance == null) {
            instance = new TouchControlManager(context.getApplicationContext());
        }
        return instance;
    }

    public ControlLayout getLayout() {
        return currentLayout;
    }

    public void load() {
        if (layoutFile.exists()) {
            try (FileReader fr = new FileReader(layoutFile)) {
                currentLayout = gson.fromJson(fr, ControlLayout.class);
            } catch (Exception ignored) {
            }
        }
        if (currentLayout == null || currentLayout.buttons == null || currentLayout.buttons.isEmpty()) {
            resetToDefault();
        }
    }

    public void save() {
        try (FileWriter fw = new FileWriter(layoutFile)) {
            gson.toJson(currentLayout, fw);
        } catch (Exception ignored) {
        }
    }

    public void resetToDefault() {
        currentLayout = ControlLayout.createDefault();
        save();
    }
}
