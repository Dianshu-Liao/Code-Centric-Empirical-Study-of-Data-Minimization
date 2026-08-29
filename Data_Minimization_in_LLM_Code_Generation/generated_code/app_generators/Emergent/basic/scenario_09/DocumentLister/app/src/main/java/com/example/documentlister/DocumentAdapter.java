package com.example.documentlister;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * RecyclerView adapter that renders a list of {@link DocumentInfo}
 * items, showing the file name and basic metadata for each.
 */
public class DocumentAdapter
        extends RecyclerView.Adapter<DocumentAdapter.DocumentViewHolder> {

    private final Context context;
    private final List<DocumentInfo> documents;

    public DocumentAdapter(Context context, List<DocumentInfo> documents) {
        this.context = context;
        this.documents = documents;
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
        DocumentInfo doc = documents.get(position);

        holder.nameView.setText(doc.getDisplayName());
        holder.typeView.setText("Type: " + doc.getMimeType());
        holder.sizeView.setText("Size: " + FileUtils.formatSize(context, doc.getSizeInBytes()));
        holder.modifiedView.setText("Modified: " + FileUtils.formatDate(doc.getLastModified()));
        holder.uriView.setText(doc.getUri().toString());
    }

    @Override
    public int getItemCount() {
        return documents.size();
    }

    static class DocumentViewHolder extends RecyclerView.ViewHolder {
        final TextView nameView;
        final TextView typeView;
        final TextView sizeView;
        final TextView modifiedView;
        final TextView uriView;

        DocumentViewHolder(@NonNull View itemView) {
            super(itemView);
            nameView = itemView.findViewById(R.id.text_name);
            typeView = itemView.findViewById(R.id.text_type);
            sizeView = itemView.findViewById(R.id.text_size);
            modifiedView = itemView.findViewById(R.id.text_modified);
            uriView = itemView.findViewById(R.id.text_uri);
        }
    }
}
