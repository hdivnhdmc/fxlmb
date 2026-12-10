package com.fxnl.launcher.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.fxnl.launcher.R;
import com.google.android.material.button.MaterialButton;
import java.util.List;

public class GenericCardAdapter extends RecyclerView.Adapter<GenericCardAdapter.VH> {
    public static class CardItem {
        public final String title;
        public final String subtitle;
        public final String actionText;
        public final Runnable onAction;

        public CardItem(String title, String subtitle, String actionText, Runnable onAction) {
            this.title = title;
            this.subtitle = subtitle;
            this.actionText = actionText;
            this.onAction = onAction;
        }
    }

    private final List<CardItem> items;

    public GenericCardAdapter(List<CardItem> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_generic_card, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        CardItem item = items.get(position);
        holder.title.setText(item.title);
        holder.subtitle.setText(item.subtitle);
        if (item.actionText == null || item.actionText.isEmpty()) {
            holder.btn.setVisibility(View.GONE);
        } else {
            holder.btn.setVisibility(View.VISIBLE);
            holder.btn.setText(item.actionText);
            holder.btn.setOnClickListener(v -> {
                if (item.onAction != null) item.onAction.run();
            });
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView subtitle;
        final MaterialButton btn;

        VH(View v) {
            super(v);
            title = v.findViewById(R.id.tv_item_title);
            subtitle = v.findViewById(R.id.tv_item_subtitle);
            btn = v.findViewById(R.id.btn_item_action);
        }
    }
}
