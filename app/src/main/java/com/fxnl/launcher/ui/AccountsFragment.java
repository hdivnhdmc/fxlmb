package com.fxnl.launcher.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.fxnl.launcher.R;
import com.fxnl.launcher.auth.AccountManager;
import com.fxnl.launcher.auth.MicrosoftAuthManager;
import com.fxnl.launcher.auth.MinecraftAccount;
import com.google.android.material.button.MaterialButton;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

public class AccountsFragment extends Fragment {
    private final List<GenericCardAdapter.CardItem> cards = new ArrayList<>();
    private GenericCardAdapter adapter;
    private TextView tvBanner;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_list_generic, container, false);
        EditText etDemo = v.findViewById(R.id.et_search);
        etDemo.setHint("Demo/Offline Username...");
        tvBanner = v.findViewById(R.id.tv_status_banner);

        MaterialButton btnMsa = v.findViewById(R.id.btn_primary_action);
        btnMsa.setText("Microsoft Login");

        RecyclerView rv = v.findViewById(R.id.recycler_view);
        rv.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new GenericCardAdapter(cards);
        rv.setAdapter(adapter);

        btnMsa.setOnClickListener(b -> startMsaFlow());
        etDemo.setOnEditorActionListener((tv, actionId, event) -> {
            AccountManager.getInstance(requireContext()).createDemoAccount(etDemo.getText().toString());
            refresh();
            return true;
        });

        refresh();
        return v;
    }

    private void startMsaFlow() {
        tvBanner.setText("Requesting Microsoft device code...");
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                MicrosoftAuthManager msa = AccountManager.getInstance(requireContext()).getMicrosoftAuthManager();
                MicrosoftAuthManager.DeviceCodeResponse dc = msa.startDeviceCodeFlow();
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        tvBanner.setText("Open " + dc.verificationUri + " and enter code: " + dc.userCode);
                        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(dc.verificationUri)));
                    });
                }
                MinecraftAccount acc = msa.pollAndCompleteAuth(dc);
                AccountManager.getInstance(requireContext()).addOrUpdateAccount(acc);
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        tvBanner.setText("Signed in as " + acc.username);
                        refresh();
                    });
                }
            } catch (Exception e) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> tvBanner.setText("Auth failed: " + e.getMessage()));
                }
            }
        });
    }

    private void refresh() {
        cards.clear();
        AccountManager am = AccountManager.getInstance(requireContext());
        MinecraftAccount active = am.getActiveAccount();
        for (MinecraftAccount acc : am.getAccounts()) {
            boolean isCurrent = active != null && acc.uuid.equals(active.uuid);
            String sub = acc.accountType.toUpperCase() + " • " + acc.uuid + (isCurrent ? " [ACTIVE]" : "");
            cards.add(new GenericCardAdapter.CardItem(acc.username, sub, isCurrent ? "Logout" : "Use", () -> {
                if (isCurrent) am.removeAccount(acc.uuid);
                else am.setActiveAccount(acc.uuid);
                refresh();
            }));
        }
        adapter.notifyDataSetChanged();
    }
}
