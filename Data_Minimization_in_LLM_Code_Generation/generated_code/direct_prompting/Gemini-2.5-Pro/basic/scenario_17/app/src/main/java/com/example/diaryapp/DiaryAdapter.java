package com.example.diaryapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class DiaryAdapter extends RecyclerView.Adapter<DiaryAdapter.ViewHolder> {

    private final List<DiaryEntry> entries;
    private final OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(DiaryEntry entry);
    }

    public DiaryAdapter(List<DiaryEntry> entries, OnItemClickListener listener) {
        this.entries = entries;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_diary_entry, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        DiaryEntry entry = entries.get(position);
        holder.bind(entry, listener);
    }

    @Override
    public int getItemCount() {
        return entries.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView entryDate, entryMood, entryContent;

        ViewHolder(View itemView) {
            super(itemView);
            entryDate = itemView.findViewById(R.id.entryDate);
            entryMood = itemView.findViewById(R.id.entryMood);
            entryContent = itemView.findViewById(R.id.entryContent);
        }

        public void bind(final DiaryEntry entry, final OnItemClickListener listener) {
            entryDate.setText(entry.getDate());
            if (entry.getMood() != null && !entry.getMood().isEmpty() && !entry.getMood().equals("None")) {
                entryMood.setText("Mood: " + entry.getMood());
                entryMood.setVisibility(View.VISIBLE);
            } else {
                entryMood.setVisibility(View.GONE);
            }
            entryContent.setText(entry.getContent());
            itemView.setOnClickListener(v -> listener.onItemClick(entry));
        }
    }
}
