package com.example.draftsaver;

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

public class DraftAdapter extends RecyclerView.Adapter<DraftAdapter.ViewHolder> {

    public interface OnDraftClickListener {
        void onDraftClick(DraftMessage draft);
        void onDraftDelete(DraftMessage draft);
    }

    private final List<DraftMessage> drafts = new ArrayList<>();
    private final OnDraftClickListener listener;
    private final SimpleDateFormat dateFormat;

    public DraftAdapter(OnDraftClickListener listener) {
        this.listener = listener;
        this.dateFormat = new SimpleDateFormat("MMM d, yyyy ・ h:mm a", Locale.getDefault());
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_draft, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        DraftMessage draft = drafts.get(position);
        holder.textPreview.setText(draft.getPreview());
        holder.textTimestamp.setText(dateFormat.format(new Date(draft.getTimestamp())));

        holder.itemView.setOnClickListener(v -> listener.onDraftClick(draft));
        holder.btnDelete.setOnClickListener(v -> listener.onDraftDelete(draft));
    }

    @Override
    public int getItemCount() {
        return drafts.size();
    }

    public void setDrafts(List<DraftMessage> newDrafts) {
        drafts.clear();
        drafts.addAll(newDrafts);
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView textPreview;
        final TextView textTimestamp;
        final ImageButton btnDelete;

        ViewHolder(View itemView) {
            super(itemView);
            textPreview = itemView.findViewById(R.id.text_preview);
            textTimestamp = itemView.findViewById(R.id.text_timestamp);
            btnDelete = itemView.findViewById(R.id.btn_delete);
        }
    }
}
