package com.example.diary;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DiaryAdapter extends RecyclerView.Adapter<DiaryAdapter.VH> {

    public interface Listener {
        void onEntryClick(DiaryEntry entry);
        void onEntryLongClick(DiaryEntry entry);
    }

    private final Listener listener;
    private final List<DiaryEntry> items = new ArrayList<>();
    private final SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());

    public DiaryAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<DiaryEntry> entries) {
        items.clear();
        if (entries != null) items.addAll(entries);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_entry, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        DiaryEntry e = items.get(position);
        holder.date.setText(fmt.format(new Date(e.createdAt)));
        holder.mood.setText(e.mood == null ? "" : e.mood);
        holder.preview.setText(e.text);

        holder.itemView.setOnClickListener(v -> listener.onEntryClick(e));
        holder.itemView.setOnLongClickListener(v -> {
            listener.onEntryLongClick(e);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView date;
        TextView mood;
        TextView preview;

        VH(@NonNull View itemView) {
            super(itemView);
            date = itemView.findViewById(R.id.itemDate);
            mood = itemView.findViewById(R.id.itemMood);
            preview = itemView.findViewById(R.id.itemPreview);
        }
    }
}
