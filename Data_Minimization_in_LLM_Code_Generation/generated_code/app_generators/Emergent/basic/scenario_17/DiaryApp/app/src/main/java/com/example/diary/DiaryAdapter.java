package com.example.diary;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.text.DateFormat;
import java.util.Date;

/**
 * RecyclerView adapter for displaying diary entries.
 */
public class DiaryAdapter extends ListAdapter<DiaryEntry, DiaryAdapter.EntryViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(DiaryEntry entry);
    }

    private final OnItemClickListener listener;

    public DiaryAdapter(OnItemClickListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    private static final DiffUtil.ItemCallback<DiaryEntry> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<DiaryEntry>() {
                @Override
                public boolean areItemsTheSame(@NonNull DiaryEntry o, @NonNull DiaryEntry n) {
                    return o.getId() == n.getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull DiaryEntry o, @NonNull DiaryEntry n) {
                    return o.getText().equals(n.getText())
                            && o.getMood().equals(n.getMood())
                            && o.getTimestamp() == n.getTimestamp();
                }
            };

    @NonNull
    @Override
    public EntryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_diary, parent, false);
        return new EntryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EntryViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    public DiaryEntry getEntryAt(int position) {
        return getItem(position);
    }

    class EntryViewHolder extends RecyclerView.ViewHolder {
        private final TextView dateView;
        private final TextView moodView;
        private final TextView textView;

        EntryViewHolder(@NonNull View itemView) {
            super(itemView);
            dateView = itemView.findViewById(R.id.text_date);
            moodView = itemView.findViewById(R.id.text_mood);
            textView = itemView.findViewById(R.id.text_body);

            itemView.setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (listener != null && pos != RecyclerView.NO_POSITION) {
                    listener.onItemClick(getItem(pos));
                }
            });
        }

        void bind(DiaryEntry entry) {
            DateFormat df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
            dateView.setText(df.format(new Date(entry.getTimestamp())));

            Mood mood = entry.moodEnum();
            if (mood == Mood.NONE) {
                moodView.setVisibility(View.GONE);
            } else {
                moodView.setVisibility(View.VISIBLE);
                moodView.setText(mood.getDisplay());
            }

            textView.setText(entry.getText());
        }
    }
}
