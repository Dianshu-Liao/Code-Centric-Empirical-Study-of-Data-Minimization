package com.example.draftmessages.ui;

import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.draftmessages.R;
import com.example.draftmessages.data.Draft;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter that renders a short preview of each draft.
 */
public final class DraftAdapter extends RecyclerView.Adapter<DraftAdapter.DraftViewHolder> {

    public interface OnDraftClickListener {
        void onDraftClick(Draft draft);
    }

    private static final int PREVIEW_MAX_CHARS = 80;

    private final List<Draft> drafts = new ArrayList<>();
    private final OnDraftClickListener listener;

    public DraftAdapter(OnDraftClickListener listener) {
        this.listener = listener;
    }

    public void submit(List<Draft> newDrafts) {
        drafts.clear();
        drafts.addAll(newDrafts);
        notifyDataSetChanged();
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
        holder.bind(drafts.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return drafts.size();
    }

    static final class DraftViewHolder extends RecyclerView.ViewHolder {
        private final TextView previewView;
        private final TextView timeView;

        DraftViewHolder(@NonNull View itemView) {
            super(itemView);
            previewView = itemView.findViewById(R.id.draft_preview);
            timeView = itemView.findViewById(R.id.draft_time);
        }

        void bind(final Draft draft, final OnDraftClickListener listener) {
            String content = draft.getContent();
            String preview = content.length() > PREVIEW_MAX_CHARS
                    ? content.substring(0, PREVIEW_MAX_CHARS) + "\u2026"
                    : content;
            previewView.setText(preview);
            timeView.setText(DateUtils.getRelativeTimeSpanString(draft.getUpdatedAt()));
            itemView.setOnClickListener(v -> listener.onDraftClick(draft));
        }
    }
}
