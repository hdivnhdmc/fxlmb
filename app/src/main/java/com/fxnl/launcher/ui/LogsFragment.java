package com.fxnl.launcher.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.fxnl.launcher.R;
import com.fxnl.launcher.logs.LogManager;
import com.google.android.material.button.MaterialButton;
import java.util.ArrayList;
import java.util.List;

public class LogsFragment extends Fragment {
    private final List<GenericCardAdapter.CardItem> cards = new ArrayList<>();
    private GenericCardAdapter adapter;
    private String levelFilter = "ALL";
    private String query = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_list_generic, container, false);
        EditText et = v.findViewById(R.id.et_search);
        et.setHint("Search logs...");
        MaterialButton btnExport = v.findViewById(R.id.btn_primary_action);
        btnExport.setText("Export");
        ((TextView) v.findViewById(R.id.tv_status_banner)).setText("Live Launcher & Game Logs");

        RecyclerView rv = v.findViewById(R.id.recycler_view);
        rv.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new GenericCardAdapter(cards);
        rv.setAdapter(adapter);

        et.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { query = s.toString(); refresh(); }
            @Override public void afterTextChanged(Editable s) {}
        });

        btnExport.setOnClickListener(b -> {
            Uri uri = FileProvider.getUriForFile(requireContext(),
                    requireContext().getPackageName() + ".fileprovider",
                    LogManager.getInstance(requireContext()).getLogFile());
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(Intent.EXTRA_STREAM, uri);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(share, "Export FXNL Logs"));
        });

        refresh();
        return v;
    }

    private void refresh() {
        cards.clear();
        java.io.File logFile = LogManager.getInstance(requireContext()).getLogFile();
        if (logFile.exists()) {
            try (java.io.BufferedReader br = new java.io.BufferedReader(new java.io.FileReader(logFile))) {
                java.util.List<String> lines = new java.util.ArrayList<>();
                String line;
                while ((line = br.readLine()) != null) {
                    if (query.isEmpty() || line.toLowerCase(java.util.Locale.US).contains(query.toLowerCase(java.util.Locale.US))) {
                        lines.add(line);
                    }
                }
                int start = Math.max(0, lines.size() - 200);
                for (int i = lines.size() - 1; i >= start; i--) {
                    cards.add(new GenericCardAdapter.CardItem("LOG", lines.get(i), "", null));
                }
            } catch (Exception ignored) {
            }
        }
        adapter.notifyDataSetChanged();
    }
}
