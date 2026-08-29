package com.example.documentlister;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.DateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DocumentAdapter extends RecyclerView.Adapter<DocumentAdapter.VH> {

    public interface SizeFormatter {
        @NonNull String format(long bytes);
    }

    private final List<DocumentItem> items;
    private final SizeFormatter sizeFormatter;

    public DocumentAdapter(List<DocumentItem> items, SizeFormatter sizeFormatter) {
        this.items = items;
        this.sizeFormatter = sizeFormatter;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.row_document, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        DocumentItem item = items.get(position);

        h.title.setText(nonEmpty(item.displayName, "(Unnamed)"));
        h.uri.setText(String.valueOf(item.uri));
        h.mime.setText("MIME: " + nonEmpty(item.mimeType, "Unknown"));
        h.size.setText("Size: " + sizeFormatter.format(item.sizeBytes));

        if (item.lastModifiedEpochMillis > 0) {
            String dt = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault())
                    .format(new Date(item.lastModifiedEpochMillis));
            h.modified.setText("Modified: " + dt);
        } else {
            h.modified.setText("Modified: Unknown");
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView uri;
        final TextView mime;
        final TextView size;
        final TextView modified;

        VH(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.txtTitle);
            uri = itemView.findViewById(R.id.txtUri);
            mime = itemView.findViewById(R.id.txtMime);
            size = itemView.findViewById(R.id.txtSize);
            modified = itemView.findViewById(R.id.txtModified);
        }
    }

    @NonNull
    private static String nonEmpty(String s, String fallback) {
        return TextUtils.isEmpty(s) ? fallback : s;
    }
}
