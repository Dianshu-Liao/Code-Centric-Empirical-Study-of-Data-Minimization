package com.example.doclister;

import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class DocumentAdapter extends RecyclerView.Adapter<DocumentAdapter.VH> {

    private final List<DocumentItem> items;

    public DocumentAdapter(List<DocumentItem> items) {
        this.items = items;
        setHasStableIds(true);
    }

    @Override
    public long getItemId(int position) {
        return items.get(position).uriString.hashCode();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.row_document, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        DocumentItem item = items.get(position);

        String title = item.displayName != null ? item.displayName : "(no name)";
        holder.title.setText(title);

        String mime = item.mimeType != null ? item.mimeType : "Unknown";
        String size = MainActivity.formatSize(item.sizeBytes);
        String modified = MainActivity.formatDate(item.lastModifiedMillis);

        holder.subtitle.setText(mime + " • " + size + " • " + modified);

        Uri uri = Uri.parse(item.uriString);
        holder.uri.setText(uri.toString());
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView subtitle;
        final TextView uri;

        VH(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.titleText);
            subtitle = itemView.findViewById(R.id.subtitleText);
            uri = itemView.findViewById(R.id.uriText);
        }
    }
}
