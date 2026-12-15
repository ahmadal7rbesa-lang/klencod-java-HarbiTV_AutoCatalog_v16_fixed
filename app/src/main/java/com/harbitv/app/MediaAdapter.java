package com.harbitv.app;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class MediaAdapter extends RecyclerView.Adapter<MediaAdapter.Holder> {

    public interface Listener {
        void onSelect(MediaItem item);
    }

    private final List<MediaItem> data = new ArrayList<>();
    private final Listener listener;
    private String selectedId = "";

    public MediaAdapter(List<MediaItem> initial, Listener listener) {
        this.listener = listener;
        setData(initial);
    }

    public void setData(List<MediaItem> items) {
        data.clear();
        if (items != null) {
            data.addAll(items);
        }
        selectedId = data.isEmpty() ? "" : data.get(0).id;
        notifyDataSetChanged();
    }

    public void setSelectedId(String id) {
        selectedId = id != null ? id : "";
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_card, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int pos) {
        MediaItem item = data.get(pos);
        h.tvTag.setText(item.category);
        h.tvArBadge.setText(item.arabicMode);
        h.tvTitle.setText(item.title);
        h.tvDate.setText("الإصدار: " + item.releaseDate);
        h.tvMeta.setText(item.meta);
        h.cardBox.setSelected(item.id.equals(selectedId));

        View.OnClickListener action = v -> {
            selectedId = item.id;
            notifyDataSetChanged();
            if (listener != null) {
                listener.onSelect(item);
            }
        };

        h.cardBox.setOnClickListener(action);
        h.cardBox.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus && listener != null) {
                selectedId = item.id;
                listener.onSelect(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final View cardBox;
        final TextView tvTag;
        final TextView tvArBadge;
        final TextView tvTitle;
        final TextView tvDate;
        final TextView tvMeta;

        Holder(@NonNull View v) {
            super(v);
            cardBox = v.findViewById(R.id.cardBox);
            tvTag = v.findViewById(R.id.tvTag);
            tvArBadge = v.findViewById(R.id.tvArBadge);
            tvTitle = v.findViewById(R.id.tvTitle);
            tvDate = v.findViewById(R.id.tvDate);
            tvMeta = v.findViewById(R.id.tvMeta);
        }
    }
}
