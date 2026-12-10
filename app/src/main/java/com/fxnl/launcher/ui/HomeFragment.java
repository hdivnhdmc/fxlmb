package com.fxnl.launcher.ui;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.fxnl.launcher.R;
import com.fxnl.launcher.auth.AccountManager;
import com.fxnl.launcher.auth.MinecraftAccount;
import com.fxnl.launcher.instances.InstanceConfig;
import com.fxnl.launcher.instances.InstanceManager;
import com.fxnl.launcher.logs.ErrorReporter;
import com.fxnl.launcher.minecraft.GameLauncher;
import com.fxnl.launcher.minecraft.VersionManager;
import com.fxnl.launcher.mods.ModManager;
import com.fxnl.launcher.runtime.JavaRuntime;
import com.fxnl.launcher.runtime.JavaRuntimeManager;
import com.fxnl.launcher.storage.StorageManager;
import com.google.android.material.button.MaterialButton;

public class HomeFragment extends Fragment {
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_home, container, false);
        refreshHome(v);
        return v;
    }

    private void refreshHome(View v) {
        if (getContext() == null) return;
        InstanceConfig instance = InstanceManager.getInstance(getContext()).getSelectedInstance();
        MinecraftAccount account = AccountManager.getInstance(getContext()).getActiveAccount();
        JavaRuntime rt = JavaRuntimeManager.getInstance(getContext()).findRuntimeForJavaVersion(instance.javaVersion);
        boolean installed = VersionManager.getInstance(getContext()).isVersionInstalled(instance.mcVersion);

        TextView tvAccount = v.findViewById(R.id.tv_home_account);
        tvAccount.setText(account != null ? account.username : "Not Signed In");

        TextView tvVer = v.findViewById(R.id.tv_home_selected_version);
        tvVer.setText(instance.name + " • Minecraft " + instance.mcVersion + " (" + instance.modloader + ")");

        TextView tvSummary = v.findViewById(R.id.tv_home_runtime_summary);
        tvSummary.setText("Java: " + (rt != null ? rt.name : "Missing Java " + instance.javaVersion)
                + " | RAM: " + instance.ramMb + " MB | Renderer: " + instance.rendererId);

        StorageManager sm = StorageManager.getInstance(getContext());
        TextView tvStorage = v.findViewById(R.id.tv_home_storage);
        tvStorage.setText("Storage Free: " + StorageManager.formatBytes(sm.getAvailableBytes())
                + " | Used: " + StorageManager.formatBytes(sm.getTotalDirectorySize(sm.getRootDir())));

        int modCount = ModManager.listMods(getContext(), instance.id).size();
        TextView tvRecent = v.findViewById(R.id.tv_home_recent_and_packs);
        tvRecent.setText("Installed Instances: " + InstanceManager.getInstance(getContext()).listInstances().size()
                + " | Active Instance Mods: " + modCount);

        TextView tvNews = v.findViewById(R.id.tv_home_news);
        tvNews.setText("FXNL News: Official Mojang manifest v2, Microsoft Device Auth, and ARM64 OpenJDK 8/17/21 ready.");

        MaterialButton btnPlay = v.findViewById(R.id.btn_home_play);
        ProgressBar pb = v.findViewById(R.id.progress_home_install);
        pb.setVisibility(View.GONE);

        if (!installed) {
            btnPlay.setText(R.string.btn_install);
            btnPlay.setOnClickListener(btn -> {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).openFragment(new VersionsFragment(), getString(R.string.nav_versions));
                }
            });
        } else {
            btnPlay.setText(R.string.btn_play);
            btnPlay.setOnClickListener(btn -> {
                ErrorReporter.LauncherError err = GameLauncher.validateBeforeLaunch(getContext(), instance);
                if (err != null) {
                    new AlertDialog.Builder(getContext())
                            .setTitle(err.title)
                            .setMessage(err.explanation + "\n\n" + err.suggestedSolution)
                            .setPositiveButton("OK", null)
                            .show();
                } else {
                    startActivity(new Intent(getContext(), GameActivity.class));
                }
            });
        }
    }
}
