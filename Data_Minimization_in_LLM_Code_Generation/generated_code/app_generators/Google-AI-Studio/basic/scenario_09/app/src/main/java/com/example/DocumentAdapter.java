package com.example;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

/**
 * Adapter to display document metadata list in a RecyclerView.
 */
public class DocumentAdapter extends RecyclerView.Adapter<DocumentAdapter.ViewHolder> {

    public interface OnItemRemoveListener {
        void onItemRemove(int position);
    }

    private final List<DocumentItem> documentList;
    private final OnItemRemoveListener removeListener;

    public DocumentAdapter(List<DocumentItem> documentList, OnItemRemoveListener removeListener) {
        this.documentList = documentList;
        this.removeListener = removeListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_document, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        DocumentItem item = documentList.get(position);

        holder.tvFileName.setText(item.getFileName());
        holder.tvMimeType.setText(holder.itemView.getContext().getString(R.string.file_type, item.getMimeType()));
        holder.tvFileSize.setText(holder.itemView.getContext().getString(R.string.file_size, item.getFormattedSize()));
        holder.tvLastModified.setText(holder.itemView.getContext().getString(R.string.last_modified, item.getFormattedLastModified()));
        holder.tvUri.setText(holder.itemView.getContext().getString(R.string.uri_label, item.getUri().toString()));

        // Set icon according to MIME type
        String mime = item.getMimeType().toLowerCase();
        if (mime.contains("pdf")) {
            holder.ivFileIcon.setImageResource(android.R.drawable.ic_menu_edit);
        } else if (mime.startsWith("image/")) {
            holder.ivFileIcon.setImageResource(android.R.drawable.ic_menu_gallery);
        } else if (mime.startsWith("text/")) {
            holder.ivFileIcon.setImageResource(android.R.drawable.ic_menu_sort_by_size);
        } else {
            holder.ivFileIcon.setImageResource(android.R.drawable.ic_menu_agenda);
        }

        holder.btnRemove.setOnClickListener(v -> {
            int currentPos = holder.getBindingAdapterPosition();
            if (currentPos != RecyclerView.NO_POSITION && removeListener != null) {
                removeListener.onItemRemove(currentPos);
            }
        });
    }

    @Override
    public int getItemCount() {
        return documentList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvFileName;
        final TextView tvMimeType;
        final TextView tvFileSize;
        final TextView tvLastModified;
        final TextView tvUri;
        final ImageView ivFileIcon;
        final ImageButton btnRemove;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvFileName = itemView.findViewById(R.id.tv_file_name);
            tvMimeType = itemView.findViewById(R.id.tv_mime_type);
            tvFileSize = itemView.findViewById(R.id.tv_file_size);
            tvLastModified = itemView.findViewById(R.id.tv_last_modified);
            tvUri = itemView.findViewById(R.id.tv_uri);
            ivFileIcon = itemView.findViewById(R.id.iv_file_icon);
            btnRemove = itemView.findViewById(R.id.btn_remove);
        }
    }
}
