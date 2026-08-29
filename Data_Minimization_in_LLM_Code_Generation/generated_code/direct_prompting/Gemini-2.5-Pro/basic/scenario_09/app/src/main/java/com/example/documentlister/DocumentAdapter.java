package com.example.documentlister;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DocumentAdapter extends RecyclerView.Adapter<DocumentAdapter.DocumentViewHolder> {

    private final List<DocumentInfo> documentList;

    public DocumentAdapter(List<DocumentInfo> documentList) {
        this.documentList = documentList;
    }

    @NonNull
    @Override
    public DocumentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.list_item_document, parent, false);
        return new DocumentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DocumentViewHolder holder, int position) {
        DocumentInfo documentInfo = documentList.get(position);
        holder.bind(documentInfo);
    }

    @Override
    public int getItemCount() {
        return documentList.size();
    }

    static class DocumentViewHolder extends RecyclerView.ViewHolder {
        private final TextView textViewFileName;
        private final TextView textViewFileSize;
        private final TextView textViewFileDate;

        public DocumentViewHolder(@NonNull View itemView) {
            super(itemView);
            textViewFileName = itemView.findViewById(R.id.textViewFileName);
            textViewFileSize = itemView.findViewById(R.id.textViewFileSize);
            textViewFileDate = itemView.findViewById(R.id.textViewFileDate);
        }

        public void bind(DocumentInfo documentInfo) {
            textViewFileName.setText(documentInfo.getName());
            textViewFileSize.setText(formatFileSize(documentInfo.getSize()));
            textViewFileDate.setText(formatDate(documentInfo.getLastModified()));
        }

        private String formatFileSize(long sizeInBytes) {
            if (sizeInBytes < 1024) {
                return sizeInBytes + " B";
            }
            int exp = (int) (Math.log(sizeInBytes) / Math.log(1024));
            char pre = "KMGTPE".charAt(exp - 1);
            return String.format(Locale.getDefault(), "%.1f %sB", sizeInBytes / Math.pow(1024, exp), pre);
        }

        private String formatDate(long timestamp) {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
            return sdf.format(new Date(timestamp));
        }
    }
}
