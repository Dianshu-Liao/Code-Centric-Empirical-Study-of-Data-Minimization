package com.documentbrowser;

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
import java.util.Locale;

public class DocumentAdapter extends RecyclerView.Adapter<DocumentAdapter.DocumentViewHolder> {

    private List<Document> documents = new ArrayList<>();
    private final DateFormat dateFormat;
    private final OnDocumentClickListener listener;

    public interface OnDocumentClickListener {
        void onDocumentClick(Document document);
    }

    public DocumentAdapter(OnDocumentClickListener listener) {
        this.listener = listener;
        this.dateFormat = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault());
    }

    public void setDocuments(List<Document> documents) {
        this.documents = documents != null ? documents : new ArrayList<>();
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
        Document doc = documents.get(position);
        holder.bind(doc);
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDocumentClick(doc);
            }
        });
    }

    @Override
    public int getItemCount() {
        return documents.size();
    }

    class DocumentViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvName;
        private final TextView tvMimeType;
        private final TextView tvSize;
        private final TextView tvDate;

        DocumentViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvName);
            tvMimeType = itemView.findViewById(R.id.tvMimeType);
            tvSize = itemView.findViewById(R.id.tvSize);
            tvDate = itemView.findViewById(R.id.tvDate);
        }

        void bind(Document doc) {
            tvName.setText(doc.getDisplayName());
            tvMimeType.setText(doc.getMimeType());
            tvSize.setText(formatSize(doc.getSize()));
            tvDate.setText(dateFormat.format(new Date(doc.getLastModified())));
        }

        private String formatSize(long bytes) {
            if (bytes < 1024) return bytes + " B";
            int exp = (int) (Math.log(bytes) / Math.log(1024));
            String[] units = {"B", "KB", "MB", "GB"};
            return String.format(Locale.getDefault(), "%.1f %s", 
                bytes / Math.pow(1024, exp), units[exp]);
        }
    }
}