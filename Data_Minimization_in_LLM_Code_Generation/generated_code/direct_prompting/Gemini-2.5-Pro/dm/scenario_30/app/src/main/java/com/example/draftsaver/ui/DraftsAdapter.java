package com.example.draftsaver.ui;

import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.draftsaver.R;
import com.example.draftsaver.db.Draft;

public class DraftsAdapter extends ListAdapter<Draft, DraftsAdapter.DraftViewHolder> {

    private final OnDraftInteractionListener listener;

    public interface OnDraftInteractionListener {
        void onDraftClicked(Draft draft);
        void onDeleteClicked(Draft draft);
    }

    public DraftsAdapter(@NonNull OnDraftInteractionListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    @NonNull
    @Override
    public DraftViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_draft, parent, false);
        return new DraftViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DraftViewHolder holder, int position) {
        Draft currentDraft = getItem(position);
        holder.bind(currentDraft, listener);
    }

    static class DraftViewHolder extends RecyclerView.ViewHolder {
        private final TextView contentTextView;
        private final TextView timestampTextView;
        private final ImageButton deleteButton;

        public DraftViewHolder(@NonNull View itemView) {
            super(itemView);
            contentTextView = itemView.findViewById(R.id.draft_content_text);
            timestampTextView = itemView.findViewById(R.id.draft_timestamp_text);
            deleteButton = itemView.findViewById(R.id.delete_button);
        }

        public void bind(Draft draft, OnDraftInteractionListener listener) {
            contentTextView.setText(draft.content);

            CharSequence relativeTime = DateUtils.getRelativeTimeSpanString(
                    draft.timestamp,
                    System.currentTimeMillis(),
                    DateUtils.MINUTE_IN_MILLIS);
            timestampTextView.setText("Saved: " + relativeTime);

            itemView.setOnClickListener(v -> listener.onDraftClicked(draft));
            deleteButton.setOnClickListener(v -> listener.onDeleteClicked(draft));
        }
    }

    private static final DiffUtil.ItemCallback<Draft> DIFF_CALLBACK = new DiffUtil.ItemCallback<Draft>() {
        @Override
        public boolean areItemsTheSame(@NonNull Draft oldItem, @NonNull Draft newItem) {
            return oldItem.id == newItem.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull Draft oldItem, @NonNull Draft newItem) {
            return oldItem.content.equals(newItem.content) && oldItem.timestamp == newItem.timestamp;
        }
    };
}
