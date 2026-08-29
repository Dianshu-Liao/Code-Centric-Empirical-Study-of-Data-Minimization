package com.example.documentlister;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class DocumentAdapter extends RecyclerView.Adapter<DocumentAdapter.ViewHolder> {

    private List<DocumentItem> documents;

    public DocumentAdapter(List<DocumentItem> documents) {
        this.documents = documents;
    }

    public void setDocuments(List<DocumentItem> documents) {
        this.documents = documents;
        notifyDataSetChanged();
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
        holder.bind(documents.get(position));
    }

    @Override
    public int getItemCount() {
        return documents != null ? documents.size() : 0;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {

        private final TextView docLabel;
        private final TextView docName;
        private final TextView docMeta;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            docLabel = itemView.findViewById(R.id.doc_label);
            docName = itemView.findViewById(R.id.doc_name);
            docMeta = itemView.findViewById(R.id.doc_meta);
        }

        void bind(DocumentItem item) {
            docLabel.setText(item.getSimpleMimeLabel());
            docName.setText(item.getName());
            docMeta.setText(item.getFormattedSize() + "  ·  " + item.getFormattedDate());
        }
    }
}
