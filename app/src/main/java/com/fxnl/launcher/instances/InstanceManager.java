package com.fxnl.launcher.instances;

import android.content.Context;
import com.fxnl.launcher.settings.SettingsManager;
import com.fxnl.launcher.storage.StorageManager;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class InstanceManager {
    private static InstanceManager instance;
    private final StorageManager storage;
    private final SettingsManager settings;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    private InstanceManager(Context context) {
        this.storage = StorageManager.getInstance(context);
        this.settings = SettingsManager.getInstance(context);
    }

    public static synchronized InstanceManager getInstance(Context context) {
        if (instance == null) {
            instance = new InstanceManager(context.getApplicationContext());
        }
        return instance;
    }

    public File getInstanceDir(String instanceId) {
        File dir = new File(storage.getInstancesDir(), instanceId);
        if (!dir.exists()) dir.mkdirs();
        new File(dir, "mods").mkdirs();
        new File(dir, "resourcepacks").mkdirs();
        new File(dir, "shaderpacks").mkdirs();
        return dir;
    }

    public List<InstanceConfig> listInstances() {
        List<InstanceConfig> list = new ArrayList<>();
        File[] dirs = storage.getInstancesDir().listFiles();
        if (dirs != null) {
            for (File d : dirs) {
                if (!d.isDirectory()) continue;
                File cfg = new File(d, "instance.json");
                if (cfg.exists()) {
                    try (FileReader fr = new FileReader(cfg)) {
                        InstanceConfig ic = gson.fromJson(fr, InstanceConfig.class);
                        if (ic != null) list.add(ic);
                    } catch (Exception ignored) {
                    }
                }
            }
        }
        if (list.isEmpty()) {
            InstanceConfig def = createInstance("FXNL Default", "1.20.4", 17, "vanilla", "");
            list.add(def);
        }
        return list;
    }

    public InstanceConfig getSelectedInstance() {
        String selectedId = settings.getSelectedInstanceId();
        List<InstanceConfig> all = listInstances();
        for (InstanceConfig ic : all) {
            if (ic.id.equals(selectedId)) return ic;
        }
        return all.get(0);
    }

    public InstanceConfig createInstance(String name, String mcVersion, int javaVersion,
                                         String modloader, String loaderVersion) {
        InstanceConfig ic = new InstanceConfig();
        ic.id = UUID.randomUUID().toString().substring(0, 8);
        ic.name = name;
        ic.mcVersion = mcVersion;
        ic.javaVersion = javaVersion;
        ic.modloader = modloader == null ? "vanilla" : modloader;
        ic.modloaderVersion = loaderVersion == null ? "" : loaderVersion;
        ic.rendererId = settings.getSelectedRendererId();
        ic.ramMb = settings.getRecommendedRamMb();
        ic.jvmArgs = settings.getCustomJvmArgs();
        saveInstance(ic);
        return ic;
    }

    public void saveInstance(InstanceConfig ic) {
        File dir = getInstanceDir(ic.id);
        try (FileWriter fw = new FileWriter(new File(dir, "instance.json"))) {
            gson.toJson(ic, fw);
        } catch (Exception ignored) {
        }
    }

    public InstanceConfig duplicateInstance(InstanceConfig source, String newName) {
        InstanceConfig copy = createInstance(newName, source.mcVersion, source.javaVersion, source.modloader, source.modloaderVersion);
        copy.rendererId = source.rendererId;
        copy.ramMb = source.ramMb;
        copy.jvmArgs = source.jvmArgs;
        saveInstance(copy);
        return copy;
    }

    public void deleteInstance(String id) {
        StorageManager.deleteRecursively(new File(storage.getInstancesDir(), id));
    }
}
