package com.example.diaryapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class DiaryAdapter extends RecyclerView.Adapter<DiaryAdapter.EntryViewHolder> {
    public interface OnEntryActionListener {
        void onEntryClick(DiaryEntry entry);
        void onEntryLongClick(DiaryEntry entry);
    }

    private final List<DiaryEntry> entries = new ArrayList<>();
    private final OnEntryActionListener listener;

    public DiaryAdapter(OnEntryActionListener listener) {
        this.listener = listener;
    }

    public void submitList(List<DiaryEntry> newEntries) {
        entries.clear();
        entries.addAll(newEntries);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public EntryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_entry, parent, false);
        return new EntryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EntryViewHolder holder, int position) {
        DiaryEntry entry = entries.get(position);
        holder.bind(entry, listener);
    }

    @Override
    public int getItemCount() {
        return entries.size();
    }

    static class EntryViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvDate;
        private final TextView tvMood;
        private final TextView tvPreview;

        EntryViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDate = itemView.findViewById(R.id.tv_date);
            tvMood = itemView.findViewById(R.id.tv_mood);
            tvPreview = itemView.findViewById(R.id.tv_preview);
        }

        void bind(DiaryEntry entry, OnEntryActionListener listener) {
            tvDate.setText(entry.getEntryDate());
            String mood = entry.getMoodTag();
            tvMood.setText(mood == null || mood.trim().isEmpty() ? "Mood: -" : "Mood: " + mood);

            String content = entry.getContent();
            if (content.length() > 80) {
                tvPreview.setText(content.substring(0, 80) + "...");
            } else {
                tvPreview.setText(content);
            }

            itemView.setOnClickListener(v -> listener.onEntryClick(entry));
            itemView.setOnLongClickListener(v -> {
                listener.onEntryLongClick(entry);
                return true;
            });
        }
    }
}
