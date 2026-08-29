package com.example.diary.ui;

import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.diary.model.DiaryEntry;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * RecyclerView Adapter for Diary Entries in Java.
 */
public class DiaryAdapter extends RecyclerView.Adapter<DiaryAdapter.DiaryViewHolder> {

    public interface OnEntryDeleteListener {
        void onDelete(DiaryEntry entry);
    }

    private final List<DiaryEntry> entryList = new ArrayList<>();
    private final OnEntryDeleteListener deleteListener;

    public DiaryAdapter(OnEntryDeleteListener deleteListener) {
        this.deleteListener = deleteListener;
    }

    public void setEntries(List<DiaryEntry> entries) {
        this.entryList.clear();
        if (entries != null) {
            this.entryList.addAll(entries);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public DiaryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_diary_entry, parent, false);
        return new DiaryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DiaryViewHolder holder, int position) {
        DiaryEntry entry = entryList.get(position);
        holder.bind(entry, deleteListener);
    }

    @Override
    public int getItemCount() {
        return entryList.size();
    }

    static class DiaryViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvMoodTag;
        private final TextView tvEntryDate;
        private final TextView tvEntryContent;
        private final ImageButton btnDelete;

        public DiaryViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMoodTag = itemView.findViewById(R.id.tv_mood_tag);
            tvEntryDate = itemView.findViewById(R.id.tv_entry_date);
            tvEntryContent = itemView.findViewById(R.id.tv_entry_content);
            btnDelete = itemView.findViewById(R.id.btn_delete_entry);
        }

        public void bind(final DiaryEntry entry, final OnEntryDeleteListener deleteListener) {
            tvMoodTag.setText(entry.getMoodTag() != null ? entry.getMoodTag() : "📝");
            
            CharSequence formattedDate = DateFormat.format("MMM dd, yyyy  hh:mm a", new Date(entry.getDateTimestamp()));
            tvEntryDate.setText(formattedDate);
            
            tvEntryContent.setText(entry.getContent());

            btnDelete.setOnClickListener(v -> {
                if (deleteListener != null) {
                    deleteListener.onDelete(entry);
                }
            });
        }
    }
}
