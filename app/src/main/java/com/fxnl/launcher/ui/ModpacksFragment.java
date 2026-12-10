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
import com.fxnl.launcher.mods.ModpackManager;
import com.fxnl.launcher.storage.StorageManager;
import com.google.android.material.button.MaterialButton;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

public class ModpacksFragment extends Fragment {
    private final List<GenericCardAdapter.CardItem> cards = new ArrayList<>();
    private GenericCardAdapter adapter;
    private TextView tvBanner;

    private final ActivityResultLauncher<Intent> pickArchive = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    if (uri != null) importModpack(uri);
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_list_generic, container, false);
        v.findViewById(R.id.et_search).setVisibility(View.GONE);
        tvBanner = v.findViewById(R.id.tv_status_banner);
        tvBanner.setText("Import Modrinth (.mrpack) or CurseForge (.zip) modpacks.");
        MaterialButton btnImport = v.findViewById(R.id.btn_primary_action);
        btnImport.setText("Import Modpack");

        RecyclerView rv = v.findViewById(R.id.recycler_view);
        rv.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new GenericCardAdapter(cards);
        rv.setAdapter(adapter);

        btnImport.setOnClickListener(b -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            pickArchive.launch(i);
        });

        refresh();
        return v;
    }

    private void importModpack(Uri uri) {
        tvBanner.setText("Importing modpack archive...");
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                File tmp = new File(StorageManager.getInstance(requireContext()).getTempDir(), "modpack_import.zip");
                try (InputStream in = requireContext().getContentResolver().openInputStream(uri);
                     FileOutputStream fos = new FileOutputStream(tmp)) {
                    byte[] buf = new byte[8192];
                    int n;
                    while (in != null && (n = in.read(buf)) != -1) fos.write(buf, 0, n);
                }
                ModpackManager.importModpackArchive(requireContext(), tmp, (msg, p, m) -> {
                    if (getActivity() != null) getActivity().runOnUiThread(() -> tvBanner.setText(msg));
                });
                if (getActivity() != null) getActivity().runOnUiThread(this::refresh);
            } catch (Exception e) {
                if (getActivity() != null) getActivity().runOnUiThread(() -> tvBanner.setText("Import failed: " + e.getMessage()));
            }
        });
    }

    private void refresh() {
        cards.clear();
        for (InstanceConfig ic : InstanceManager.getInstance(requireContext()).listInstances()) {
            if (!"vanilla".equals(ic.modloader)) {
                cards.add(new GenericCardAdapter.CardItem(ic.name, "MC " + ic.mcVersion + " • " + ic.modloader, "Remove", () -> {
                    InstanceManager.getInstance(requireContext()).deleteInstance(ic.id);
                    refresh();
                }));
            }
        }
        adapter.notifyDataSetChanged();
    }
}
