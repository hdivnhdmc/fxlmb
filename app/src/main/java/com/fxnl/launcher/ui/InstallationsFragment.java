package com.fxnl.launcher.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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
import com.fxnl.launcher.settings.SettingsManager;
import com.google.android.material.button.MaterialButton;
import java.util.ArrayList;
import java.util.List;

public class InstallationsFragment extends Fragment {
    private final List<GenericCardAdapter.CardItem> cards = new ArrayList<>();
    private GenericCardAdapter adapter;
    private TextView tvBanner;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_list_generic, container, false);
        v.findViewById(R.id.et_search).setVisibility(View.GONE);
        tvBanner = v.findViewById(R.id.tv_status_banner);
        MaterialButton btnNew = v.findViewById(R.id.btn_primary_action);
        btnNew.setText("New Instance");

        RecyclerView rv = v.findViewById(R.id.recycler_view);
        rv.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new GenericCardAdapter(cards);
        rv.setAdapter(adapter);

        btnNew.setOnClickListener(b -> {
            InstanceManager.getInstance(requireContext()).createInstance("FXNL Instance", "1.20.4", 17, "vanilla", "");
            refresh();
        });

        refresh();
        return v;
    }

    private void refresh() {
        cards.clear();
        String activeId = SettingsManager.getInstance(requireContext()).getSelectedInstanceId();
        List<InstanceConfig> list = InstanceManager.getInstance(requireContext()).listInstances();
        tvBanner.setText("Installations: " + list.size());
        for (InstanceConfig ic : list) {
            boolean isDef = ic.id.equals(activeId);
            String sub = "MC " + ic.mcVersion + " • " + ic.modloader + " • RAM " + ic.ramMb + "MB" + (isDef ? " [ACTIVE]" : "");
            cards.add(new GenericCardAdapter.CardItem(ic.name, sub, isDef ? "Duplicate" : "Activate", () -> {
                if (isDef) {
                    InstanceManager.getInstance(requireContext()).duplicateInstance(ic, ic.name + " Copy");
                } else {
                    SettingsManager.getInstance(requireContext()).setSelectedInstanceId(ic.id);
                    Toast.makeText(getContext(), "Selected " + ic.name, Toast.LENGTH_SHORT).show();
                }
                refresh();
            }));
        }
        adapter.notifyDataSetChanged();
    }
}
