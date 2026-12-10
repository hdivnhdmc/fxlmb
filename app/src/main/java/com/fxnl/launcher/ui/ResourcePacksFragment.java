package com.fxnl.launcher.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.fxnl.launcher.R;
import com.fxnl.launcher.graphics.RendererManager;
import com.fxnl.launcher.instances.InstanceConfig;
import com.fxnl.launcher.instances.InstanceManager;
import com.fxnl.launcher.mods.PackManager;
import java.util.ArrayList;
import java.util.List;

public class ResourcePacksFragment extends Fragment {
    private final List<GenericCardAdapter.CardItem> cards = new ArrayList<>();
    private GenericCardAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_list_generic, container, false);
        v.findViewById(R.id.layout_top_controls).setVisibility(View.GONE);
        TextView tvBanner = v.findViewById(R.id.tv_status_banner);

        InstanceConfig ic = InstanceManager.getInstance(requireContext()).getSelectedInstance();
        RendererManager.RendererInfo r = RendererManager.getInstance(requireContext()).resolveBestOrFallback(ic.rendererId);
        if ("shaderpacks".equals("resourcepacks") && !r.supportsShaders) {
            tvBanner.setText("Resource Packs — Warning: Current renderer (" + r.name + ") has limited/no shader support.");
        } else {
            tvBanner.setText("Resource Packs for " + ic.name);
        }

        RecyclerView rv = v.findViewById(R.id.recycler_view);
        rv.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new GenericCardAdapter(cards);
        rv.setAdapter(adapter);
        refresh();
        return v;
    }

    private void refresh() {
        cards.clear();
        InstanceConfig ic = InstanceManager.getInstance(requireContext()).getSelectedInstance();
        for (PackManager.PackItem p : PackManager.listPacks(requireContext(), ic.id, "resourcepacks")) {
            cards.add(new GenericCardAdapter.CardItem(p.name, p.enabled ? "Enabled" : "Disabled", p.enabled ? "Disable" : "Enable", () -> {
                PackManager.togglePack(p);
                refresh();
            }));
        }
        adapter.notifyDataSetChanged();
    }
}
