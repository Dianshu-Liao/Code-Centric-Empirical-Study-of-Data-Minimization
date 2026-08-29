package com.example.documentlister;

import android.content.Context;
import android.text.format.Formatter;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * RecyclerView adapter that renders the basic metadata for each selected document.
 */
final class DocumentAdapter extends RecyclerView.Adapter<DocumentAdapter.DocumentViewHolder> {

    private final List<DocumentItem> items = new ArrayList<>();

    void submit(List<DocumentItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public DocumentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_document, parent, false);
        return new DocumentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DocumentViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class DocumentViewHolder extends RecyclerView.ViewHolder {

        private final TextView nameView;
        private final TextView metaView;

        DocumentViewHolder(@NonNull View itemView) {
            super(itemView);
            nameView = itemView.findViewById(R.id.document_name);
            metaView = itemView.findViewById(R.id.document_meta);
        }

        void bind(DocumentItem item) {
            Context context = itemView.getContext();
            nameView.setText(item.getDisplayName());

            String size = item.getSizeBytes() >= 0
                    ? Formatter.formatShortFileSize(context, item.getSizeBytes())
                    : context.getString(R.string.unknown);

            String modified = item.getLastModified() >= 0
                    ? DateFormat.getDateTimeInstance().format(new Date(item.getLastModified()))
                    : context.getString(R.string.unknown);

            String mime = item.getMimeType() != null
                    ? item.getMimeType()
                    : context.getString(R.string.unknown);

            metaView.setText(context.getString(R.string.metadata_format, mime, size, modified));
        }
    }
}
