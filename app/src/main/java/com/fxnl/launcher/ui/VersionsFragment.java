package com.fxnl.launcher.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.fxnl.launcher.R;
import com.fxnl.launcher.instances.InstanceConfig;
import com.fxnl.launcher.instances.InstanceManager;
import com.fxnl.launcher.minecraft.MinecraftVersion;
import com.fxnl.launcher.minecraft.VersionInstaller;
import com.fxnl.launcher.minecraft.VersionManager;
import com.google.android.material.button.MaterialButton;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;

public class VersionsFragment extends Fragment {
    private final List<MinecraftVersion> allVersions = new ArrayList<>();
    private final List<GenericCardAdapter.CardItem> cards = new ArrayList<>();
    private GenericCardAdapter adapter;
    private TextView tvBanner;
    private String filterType = "release";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_list_generic, container, false);
        tvBanner = v.findViewById(R.id.tv_status_banner);
        EditText etSearch = v.findViewById(R.id.et_search);
        MaterialButton btnFilter = v.findViewById(R.id.btn_primary_action);
        btnFilter.setText("Filter: Release");

        RecyclerView rv = v.findViewById(R.id.recycler_view);
        rv.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new GenericCardAdapter(cards);
        rv.setAdapter(adapter);

        btnFilter.setOnClickListener(b -> {
            if ("release".equals(filterType)) filterType = "snapshot";
            else if ("snapshot".equals(filterType)) filterType = "ALL";
            else filterType = "release";
            btnFilter.setText("Filter: " + filterType);
            applyFilter(etSearch.getText().toString());
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { applyFilter(s.toString()); }
            @Override public void afterTextChanged(Editable s) {}
        });

        loadVersions();
        return v;
    }

    private void loadVersions() {
        tvBanner.setText("Fetching Mojang version_manifest_v2.json...");
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                List<MinecraftVersion> fetched = VersionManager.getInstance(requireContext()).fetchVersions(true);
                allVersions.clear();
                allVersions.addAll(fetched);
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        tvBanner.setText("Loaded " + allVersions.size() + " official Minecraft versions.");
                        applyFilter("");
                    });
                }
            } catch (Exception e) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> tvBanner.setText("Error: " + e.getMessage()));
                }
            }
        });
    }

    private void applyFilter(String query) {
        cards.clear();
        String q = query.toLowerCase(Locale.US);
        int limit = 0;
        for (MinecraftVersion mv : allVersions) {
            if (!"ALL".equals(filterType) && !filterType.equals(mv.type)) continue;
            if (!q.isEmpty() && !mv.id.toLowerCase(Locale.US).contains(q)) continue;
            String sub = mv.type + " • " + (mv.installed ? "Installed" : "Not Installed");
            cards.add(new GenericCardAdapter.CardItem(mv.id, sub, mv.installed ? "Select" : "Install", () -> installOrSelect(mv)));
            if (++limit >= 120) break;
        }
        adapter.notifyDataSetChanged();
    }

    private void installOrSelect(MinecraftVersion mv) {
        if (mv.installed) {
            InstanceConfig ic = InstanceManager.getInstance(requireContext()).getSelectedInstance();
            ic.mcVersion = mv.id;
            InstanceManager.getInstance(requireContext()).saveInstance(ic);
            Toast.makeText(getContext(), "Selected " + mv.id, Toast.LENGTH_SHORT).show();
            return;
        }
        tvBanner.setText("Installing " + mv.id + "...");
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                int reqJava = new VersionInstaller(requireContext()).installVersion(mv, (stage, cur, tot) -> {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> tvBanner.setText(mv.id + ": " + stage + " (" + cur + "%)"));
                    }
                });
                InstanceConfig ic = InstanceManager.getInstance(requireContext()).getSelectedInstance();
                ic.mcVersion = mv.id;
                ic.javaVersion = reqJava;
                InstanceManager.getInstance(requireContext()).saveInstance(ic);
                mv.installed = true;
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        tvBanner.setText("Installed " + mv.id + " (Requires Java " + reqJava + ")");
                        applyFilter("");
                    });
                }
            } catch (Exception e) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> tvBanner.setText("Install failed: " + e.getMessage()));
                }
            }
        });
    }
}
