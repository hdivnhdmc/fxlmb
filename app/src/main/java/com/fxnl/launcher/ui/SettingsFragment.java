package com.fxnl.launcher.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.fxnl.launcher.R;
import com.fxnl.launcher.app.FXNLApplication;
import com.fxnl.launcher.instances.InstanceConfig;
import com.fxnl.launcher.instances.InstanceManager;
import com.fxnl.launcher.runtime.RuntimeInstaller;
import com.fxnl.launcher.settings.SettingsManager;
import com.fxnl.launcher.storage.StorageManager;
import java.util.concurrent.Executors;

public class SettingsFragment extends Fragment {
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_settings, container, false);
        SettingsManager sm = SettingsManager.getInstance(requireContext());

        TextView tvRam = v.findViewById(R.id.tv_ram_label);
        SeekBar seekRam = v.findViewById(R.id.seek_ram);
        int maxSafe = sm.getSafeMaxRamMb();
        seekRam.setMax(Math.max(512, maxSafe - 512));
        seekRam.setProgress(Math.max(0, sm.getRamAllocationMb() - 512));
        tvRam.setText("RAM Allocation: " + sm.getRamAllocationMb() + " MB (Safe Max: " + maxSafe + " MB)");

        seekRam.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int p, boolean fromUser) {
                int mb = 512 + p;
                tvRam.setText("RAM Allocation: " + mb + " MB (Safe Max: " + maxSafe + " MB)");
                if (fromUser) {
                    sm.setRamAllocationMb(mb);
                    InstanceConfig ic = InstanceManager.getInstance(requireContext()).getSelectedInstance();
                    ic.ramMb = mb;
                    InstanceManager.getInstance(requireContext()).saveInstance(ic);
                }
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });

        EditText etJvm = v.findViewById(R.id.et_jvm_args);
        etJvm.setText(sm.getCustomJvmArgs());
        etJvm.setOnFocusChangeListener((view, hasFocus) -> {
            if (!hasFocus) sm.setCustomJvmArgs(etJvm.getText().toString());
        });

        v.findViewById(R.id.btn_toggle_lang).setOnClickListener(b -> {
            String next = "ar".equals(sm.getLanguageCode()) ? "en" : "ar";
            sm.setLanguageCode(next);
            requireActivity().recreate();
        });

        v.findViewById(R.id.btn_toggle_theme).setOnClickListener(b -> {
            int next = sm.getThemeMode() == SettingsManager.THEME_DARK
                    ? SettingsManager.THEME_LIGHT : SettingsManager.THEME_DARK;
            sm.setThemeMode(next);
            FXNLApplication.applyTheme(next);
        });

        v.findViewById(R.id.btn_install_java17).setOnClickListener(b -> installJava(17));
        v.findViewById(R.id.btn_install_java21).setOnClickListener(b -> installJava(21));

        v.findViewById(R.id.btn_clear_temp).setOnClickListener(b -> {
            long freed = StorageManager.getInstance(requireContext()).clearTempFiles();
            Toast.makeText(getContext(), "Freed " + StorageManager.formatBytes(freed), Toast.LENGTH_SHORT).show();
        });
        return v;
    }

    private void installJava(int major) {
        Toast.makeText(getContext(), "Downloading OpenJDK " + major + " ARM64...", Toast.LENGTH_SHORT).show();
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                boolean ok = RuntimeInstaller.installRuntime(requireContext(), major, null);
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> Toast.makeText(getContext(),
                            ok ? "Java " + major + " installed!" : "Java " + major + " verification failed",
                            Toast.LENGTH_LONG).show());
                }
            } catch (Exception e) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> Toast.makeText(getContext(),
                            "Java install error: " + e.getMessage(), Toast.LENGTH_LONG).show());
                }
            }
        });
    }
}
