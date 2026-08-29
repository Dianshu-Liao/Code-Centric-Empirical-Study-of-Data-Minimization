package com.example.diary.ui;

import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.diary.R;
import com.example.diary.data.DiaryEntry;
import com.example.diary.data.Mood;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter rendering diary entries. Text is truncated for the list preview;
 * the full (decrypted) content is only shown in the edit screen.
 */
public class EntryAdapter extends RecyclerView.Adapter<EntryAdapter.EntryViewHolder> {

    public interface OnEntryClickListener {
        void onEntryClick(@NonNull DiaryEntry entry);
    }

    private final List<DiaryEntry> items = new ArrayList<>();
    private final OnEntryClickListener listener;

    public EntryAdapter(@NonNull OnEntryClickListener listener) {
        this.listener = listener;
    }

    public void setItems(@NonNull List<DiaryEntry> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public EntryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_entry, parent, false);
        return new EntryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EntryViewHolder holder, int position) {
        holder.bind(items.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class EntryViewHolder extends RecyclerView.ViewHolder {
        private final TextView dateView;
        private final TextView moodView;
        private final TextView previewView;

        EntryViewHolder(@NonNull View itemView) {
            super(itemView);
            dateView = itemView.findViewById(R.id.entry_date);
            moodView = itemView.findViewById(R.id.entry_mood);
            previewView = itemView.findViewById(R.id.entry_preview);
        }

        void bind(@NonNull final DiaryEntry entry, @NonNull final OnEntryClickListener listener) {
            CharSequence relative = DateUtils.getRelativeTimeSpanString(
                    entry.getCreatedAt(),
                    System.currentTimeMillis(),
                    DateUtils.MINUTE_IN_MILLIS);
            dateView.setText(relative);

            Mood mood = entry.getMood();
            moodView.setText(mood == Mood.NONE ? "" : mood.label());

            previewView.setText(entry.getText());

            itemView.setOnClickListener(v -> listener.onEntryClick(entry));
        }
    }
}
