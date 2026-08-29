package com.diary.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.diary.app.R;
import com.diary.app.data.DiaryEntry;
import com.diary.app.util.MoodUtils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * RecyclerView adapter for the diary entry list.
 * Uses ListAdapter with DiffUtil for efficient updates.
 */
public class DiaryAdapter extends ListAdapter<DiaryEntry, DiaryAdapter.ViewHolder> {

    private static final SimpleDateFormat DATE_FORMAT =
            new SimpleDateFormat("MMM dd, yyyy  ·  h:mm a", Locale.getDefault());

    private final OnEntryClickListener listener;

    public interface OnEntryClickListener {
        void onEntryClick(DiaryEntry entry);
    }

    public DiaryAdapter(OnEntryClickListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    private static final DiffUtil.ItemCallback<DiaryEntry> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<DiaryEntry>() {
                @Override
                public boolean areItemsTheSame(@NonNull DiaryEntry oldItem, @NonNull DiaryEntry newItem) {
                    return oldItem.getId() == newItem.getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull DiaryEntry oldItem, @NonNull DiaryEntry newItem) {
                    return oldItem.getTitle().equals(newItem.getTitle())
                            && oldItem.getUpdatedAt() == newItem.getUpdatedAt()
                            && (oldItem.getMood() == null
                                ? newItem.getMood() == null
                                : oldItem.getMood().equals(newItem.getMood()));
                }
            };

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_diary_entry, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        DiaryEntry entry = getItem(position);
        holder.bind(entry, listener);
    }

    static class ViewHolder extends RecyclerView.ViewHolder {

        private final TextView titleText;
        private final TextView dateText;
        private final TextView moodText;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            titleText = itemView.findViewById(R.id.text_title);
            dateText = itemView.findViewById(R.id.text_date);
            moodText = itemView.findViewById(R.id.text_mood);
        }

        void bind(DiaryEntry entry, OnEntryClickListener listener) {
            titleText.setText(entry.getTitle());

            String formattedDate = DATE_FORMAT.format(new Date(entry.getCreatedAt()));
            dateText.setText(formattedDate);

            String mood = entry.getMood();
            if (mood != null && !mood.isEmpty()) {
                String emoji = MoodUtils.getEmoji(mood);
                String label = MoodUtils.getLabel(mood);
                moodText.setText(emoji + " " + label);
                moodText.setVisibility(View.VISIBLE);
            } else {
                moodText.setVisibility(View.GONE);
            }

            itemView.setOnClickListener(v -> listener.onEntryClick(entry));
        }
    }
}
