package com.example;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class DocumentAdapter extends RecyclerView.Adapter<DocumentAdapter.ViewHolder> {

    public interface OnDocumentActionListener {
        void onInfoClick(DocumentMetadata document);
        void onDeleteClick(DocumentMetadata document);
    }

    private final Context context;
    private final List<DocumentMetadata> documents = new ArrayList<>();
    private final OnDocumentActionListener actionListener;

    public DocumentAdapter(Context context, OnDocumentActionListener actionListener) {
        this.context = context;
        this.actionListener = actionListener;
    }

    public void setDocuments(List<DocumentMetadata> newList) {
        documents.clear();
        if (newList != null) {
            documents.addAll(newList);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_document, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        DocumentMetadata doc = documents.get(position);
        holder.tvName.setText(doc.getDisplayName());
        holder.tvSize.setText(doc.getFormattedSize());
        holder.tvMime.setText(doc.getMimeType() + " • " + doc.getFormattedDate());

        // Select appropriate vector icon based on MIME type
        String mime = doc.getMimeType().toLowerCase();
        if (mime.contains("pdf")) {
            holder.imgIcon.setImageResource(R.drawable.ic_pdf);
        } else if (mime.contains("image")) {
            holder.imgIcon.setImageResource(R.drawable.ic_image);
        } else if (mime.contains("text") || mime.contains("plain")) {
            holder.imgIcon.setImageResource(R.drawable.ic_text);
        } else if (mime.contains("json") || mime.contains("xml") || mime.contains("html") || mime.contains("javascript")) {
            holder.imgIcon.setImageResource(R.drawable.ic_code);
        } else {
            holder.imgIcon.setImageResource(R.drawable.ic_document);
        }

        holder.btnInfo.setOnClickListener(v -> {
            if (actionListener != null) {
                actionListener.onInfoClick(doc);
            }
        });

        holder.btnDelete.setOnClickListener(v -> {
            if (actionListener != null) {
                actionListener.onDeleteClick(doc);
            }
        });

        holder.itemView.setOnClickListener(v -> {
            if (actionListener != null) {
                actionListener.onInfoClick(doc);
            }
        });
    }

    @Override
    public int getItemCount() {
        return documents.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView imgIcon;
        final TextView tvName;
        final TextView tvSize;
        final TextView tvMime;
        final ImageButton btnInfo;
        final ImageButton btnDelete;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgIcon = itemView.findViewById(R.id.img_file_icon);
            tvName = itemView.findViewById(R.id.tv_file_name);
            tvSize = itemView.findViewById(R.id.tv_file_size);
            tvMime = itemView.findViewById(R.id.tv_file_mime);
            btnInfo = itemView.findViewById(R.id.btn_info);
            btnDelete = itemView.findViewById(R.id.btn_delete);
        }
    }
}
