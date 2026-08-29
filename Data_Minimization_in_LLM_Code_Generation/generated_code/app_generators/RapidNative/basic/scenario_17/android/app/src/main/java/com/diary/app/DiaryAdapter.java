package com.diary.app;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DiaryAdapter extends RecyclerView.Adapter<DiaryAdapter.ViewHolder> {

    private List<DiaryEntry> entries = new ArrayList<>();
    private OnEntryClickListener listener;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy · hh:mm a", Locale.getDefault());

    public interface OnEntryClickListener {
        void onEntryClick(DiaryEntry entry);
        void onEntryDelete(DiaryEntry entry);
    }

    public DiaryAdapter(OnEntryClickListener listener) {
        this.listener = listener;
    }

    public void setEntries(List<DiaryEntry> entries) {
        this.entries = entries;
        notifyDataSetChanged();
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
        holder.titleText.setText(entry.getTitle());
        holder.moodText.setText(entry.getMoodEmoji());

        String preview = entry.getContent();
        if (preview.length() > 120) {
            preview = preview.substring(0, 120) + "...";
        }
        holder.previewText.setText(preview);
        holder.dateText.setText(dateFormat.format(new Date(entry.getCreatedAt())));

        holder.itemView.setOnClickListener(v -> listener.onEntryClick(entry));
        holder.deleteButton.setOnClickListener(v -> listener.onEntryDelete(entry));
    }

    @Override
    public int getItemCount() {
        return entries.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView titleText, previewText, dateText, moodText;
        ImageButton deleteButton;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            titleText = itemView.findViewById(R.id.tv_title);
            previewText = itemView.findViewById(R.id.tv_preview);
            dateText = itemView.findViewById(R.id.tv_date);
            moodText = itemView.findViewById(R.id.tv_mood);
            deleteButton = itemView.findViewById(R.id.btn_delete);
        }
    }
}
