package com.fxnl.launcher.ui;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.fxnl.launcher.R;
import com.fxnl.launcher.instances.InstanceConfig;
import com.fxnl.launcher.instances.InstanceManager;
import com.fxnl.launcher.mods.ModManager;
import com.google.android.material.button.MaterialButton;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class ModsFragment extends Fragment {
    private final List<GenericCardAdapter.CardItem> cards = new ArrayList<>();
    private GenericCardAdapter adapter;
    private TextView tvBanner;

    private final ActivityResultLauncher<Intent> pickJar = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    if (uri != null) importModUri(uri);
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_list_generic, container, false);
        v.findViewById(R.id.et_search).setVisibility(View.GONE);
        tvBanner = v.findViewById(R.id.tv_status_banner);
        MaterialButton btnImport = v.findViewById(R.id.btn_primary_action);
        btnImport.setText("Import .JAR");

        RecyclerView rv = v.findViewById(R.id.recycler_view);
        rv.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new GenericCardAdapter(cards);
        rv.setAdapter(adapter);

        btnImport.setOnClickListener(b -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            pickJar.launch(i);
        });

        refresh();
        return v;
    }

    private void importModUri(Uri uri) {
        InstanceConfig ic = InstanceManager.getInstance(requireContext()).getSelectedInstance();
        File modsDir = new File(InstanceManager.getInstance(requireContext()).getInstanceDir(ic.id), "mods");
        File out = new File(modsDir, "imported_" + System.currentTimeMillis() + ".jar");
        try (InputStream in = requireContext().getContentResolver().openInputStream(uri);
             FileOutputStream fos = new FileOutputStream(out)) {
            byte[] buf = new byte[8192];
            int n;
            while (in != null && (n = in.read(buf)) != -1) fos.write(buf, 0, n);
            refresh();
        } catch (Exception e) {
            tvBanner.setText("Import failed: " + e.getMessage());
        }
    }

    private void refresh() {
        cards.clear();
        InstanceConfig ic = InstanceManager.getInstance(requireContext()).getSelectedInstance();
        List<ModManager.ModItem> mods = ModManager.listMods(requireContext(), ic.id);
        tvBanner.setText("Mods for " + ic.name + ": " + mods.size());
        for (ModManager.ModItem m : mods) {
            String sub = "v" + m.version + " • " + (m.enabled ? "Enabled" : "Disabled")
                    + (m.warning != null ? " • ⚠ " + m.warning : "");
            cards.add(new GenericCardAdapter.CardItem(m.name, sub, m.enabled ? "Disable" : "Enable", () -> {
                ModManager.toggleMod(m);
                refresh();
            }));
        }
        adapter.notifyDataSetChanged();
    }
}
