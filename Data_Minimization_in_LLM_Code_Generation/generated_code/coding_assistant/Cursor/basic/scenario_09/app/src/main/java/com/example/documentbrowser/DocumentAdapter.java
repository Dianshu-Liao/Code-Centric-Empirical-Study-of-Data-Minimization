package com.example.documentbrowser;

import android.text.format.DateFormat;
import android.text.format.Formatter;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class DocumentAdapter extends RecyclerView.Adapter<DocumentAdapter.DocumentViewHolder> {
    private final List<DocumentItem> items = new ArrayList<>();

    public void submitList(List<DocumentItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public DocumentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_document, parent, false);
        return new DocumentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DocumentViewHolder holder, int position) {
        DocumentItem item = items.get(position);
        holder.nameTextView.setText(item.getDisplayName());

        String sizeText = item.getSizeBytes() >= 0
                ? Formatter.formatShortFileSize(holder.itemView.getContext(), item.getSizeBytes())
                : "Unknown size";

        String dateText = item.getLastModifiedMillis() > 0
                ? DateFormat.getMediumDateFormat(holder.itemView.getContext()).format(new Date(item.getLastModifiedMillis()))
                : "Unknown date";

        String detail = "Type: " + item.getMimeType() + "  |  Size: " + sizeText + "  |  Modified: " + dateText;
        holder.detailTextView.setText(detail);
        holder.uriTextView.setText(item.getUri().toString());
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class DocumentViewHolder extends RecyclerView.ViewHolder {
        private final TextView nameTextView;
        private final TextView detailTextView;
        private final TextView uriTextView;

        DocumentViewHolder(@NonNull View itemView) {
            super(itemView);
            nameTextView = itemView.findViewById(R.id.documentNameTextView);
            detailTextView = itemView.findViewById(R.id.documentMetaTextView);
            uriTextView = itemView.findViewById(R.id.documentUriTextView);
        }
    }
}
