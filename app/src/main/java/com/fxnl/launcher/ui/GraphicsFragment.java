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
import com.fxnl.launcher.graphics.RendererManager;
import com.fxnl.launcher.instances.InstanceConfig;
import com.fxnl.launcher.instances.InstanceManager;
import com.fxnl.launcher.settings.SettingsManager;
import java.util.ArrayList;
import java.util.List;

public class GraphicsFragment extends Fragment {
    private final List<GenericCardAdapter.CardItem> cards = new ArrayList<>();
    private GenericCardAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_list_generic, container, false);
        v.findViewById(R.id.layout_top_controls).setVisibility(View.GONE);
        TextView tvBanner = v.findViewById(R.id.tv_status_banner);
        tvBanner.setText("Graphics & Rendering Backends (Hardware Verified)");

        RecyclerView rv = v.findViewById(R.id.recycler_view);
        rv.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new GenericCardAdapter(cards);
        rv.setAdapter(adapter);
        refresh();
        return v;
    }

    private void refresh() {
        cards.clear();
        String current = SettingsManager.getInstance(requireContext()).getSelectedRendererId();
        for (RendererManager.RendererInfo r : RendererManager.getInstance(requireContext()).getAvailableRenderers()) {
            String sub = r.description + "\n" + r.compatibilityNote + (r.id.equals(current) ? " [SELECTED]" : "");
            cards.add(new GenericCardAdapter.CardItem(r.name, sub, r.supportedOnDevice ? "Select" : "Unsupported", () -> {
                if (!r.supportedOnDevice) {
                    Toast.makeText(getContext(), "Renderer not supported on this device", Toast.LENGTH_SHORT).show();
                    return;
                }
                SettingsManager.getInstance(requireContext()).setSelectedRendererId(r.id);
                InstanceConfig ic = InstanceManager.getInstance(requireContext()).getSelectedInstance();
                ic.rendererId = r.id;
                InstanceManager.getInstance(requireContext()).saveInstance(ic);
                refresh();
            }));
        }
        adapter.notifyDataSetChanged();
    }
}
