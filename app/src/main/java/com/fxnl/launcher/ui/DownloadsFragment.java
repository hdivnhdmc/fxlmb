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
import com.fxnl.launcher.downloads.DownloadManager;
import com.fxnl.launcher.downloads.DownloadTask;
import com.fxnl.launcher.storage.StorageManager;
import java.util.ArrayList;
import java.util.List;

public class DownloadsFragment extends Fragment implements DownloadManager.TaskListener {
    private final List<GenericCardAdapter.CardItem> cards = new ArrayList<>();
    private GenericCardAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_list_generic, container, false);
        v.findViewById(R.id.layout_top_controls).setVisibility(View.GONE);
        ((TextView) v.findViewById(R.id.tv_status_banner)).setText("Download Queue");

        RecyclerView rv = v.findViewById(R.id.recycler_view);
        rv.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new GenericCardAdapter(cards);
        rv.setAdapter(adapter);
        DownloadManager.getInstance(requireContext()).addListener(this);
        refresh();
        return v;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        DownloadManager.getInstance(requireContext()).removeListener(this);
    }

    @Override
    public void onTaskUpdated(DownloadTask task) {
        if (getActivity() != null) getActivity().runOnUiThread(this::refresh);
    }

    private void refresh() {
        cards.clear();
        for (DownloadTask t : DownloadManager.getInstance(requireContext()).getTasks()) {
            String sub = t.status.name() + " • " + t.getProgressPercent() + "% • "
                    + StorageManager.formatBytes(t.speedBytesPerSec) + "/s";
            String action = t.status == DownloadTask.Status.FAILED ? "Retry" : "Cancel";
            cards.add(new GenericCardAdapter.CardItem(t.title, sub, action, () -> {
                if (t.status == DownloadTask.Status.FAILED) DownloadManager.getInstance(requireContext()).retry(t);
                else DownloadManager.getInstance(requireContext()).cancel(t);
            }));
        }
        adapter.notifyDataSetChanged();
    }
}
