package com.example.documentlister;

import android.content.Context;
import android.text.format.Formatter;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DocumentAdapter extends RecyclerView.Adapter<DocumentAdapter.DocumentViewHolder> {

    private final List<Document> documents = new ArrayList<>();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());

    @NonNull
    @Override
    public DocumentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.list_item_document, parent, false);
        return new DocumentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DocumentViewHolder holder, int position) {
        Document document = documents.get(position);
        holder.bind(document, dateFormat);
    }

    @Override
    public int getItemCount() {
        return documents.size();
    }

    public void setDocuments(List<Document> newDocuments) {
        documents.clear();
        documents.addAll(newDocuments);
        notifyDataSetChanged(); // For simplicity. In a real app, use DiffUtil.
    }

    static class DocumentViewHolder extends RecyclerView.ViewHolder {
        private final TextView nameTextView;
        private final TextView sizeTextView;
        private final TextView modifiedTextView;

        public DocumentViewHolder(@NonNull View itemView) {
            super(itemView);
            nameTextView = itemView.findViewById(R.id.text_view_name);
            sizeTextView = itemView.findViewById(R.id.text_view_size);
            modifiedTextView = itemView.findViewById(R.id.text_view_modified);
        }

        public void bind(Document document, SimpleDateFormat dateFormat) {
            Context context = itemView.getContext();
            nameTextView.setText(document.getName());

            // Format size for human readability
            String formattedSize = Formatter.formatShortFileSize(context, document.getSize());
            sizeTextView.setText(formattedSize);

            // Format last modified date
            String formattedDate = dateFormat.format(new Date(document.getLastModified()));
            modifiedTextView.setText("Modified: " + formattedDate);
        }
    }
}
