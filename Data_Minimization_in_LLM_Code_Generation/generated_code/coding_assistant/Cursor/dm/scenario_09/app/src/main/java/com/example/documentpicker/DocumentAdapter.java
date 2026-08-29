package com.example.documentpicker;

import android.content.Context;
import android.text.format.Formatter;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class DocumentAdapter extends BaseAdapter {

    private final LayoutInflater inflater;
    private final Context context;
    private final List<DocumentItem> items = new ArrayList<>();

    public DocumentAdapter(Context context) {
        this.context = context;
        this.inflater = LayoutInflater.from(context);
    }

    public void submitItems(List<DocumentItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return items.size();
    }

    @Override
    public DocumentItem getItem(int position) {
        return items.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_document, parent, false);
            holder = new ViewHolder(convertView);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        DocumentItem item = getItem(position);
        holder.title.setText(resolveTitle(item));
        holder.meta.setText(buildMetaLine(item));
        return convertView;
    }

    private String resolveTitle(DocumentItem item) {
        String value = item.getDisplayName();
        if (value == null || value.trim().isEmpty()) {
            return context.getString(R.string.unknown_name);
        }
        return value;
    }

    private String buildMetaLine(DocumentItem item) {
        String mime = item.getMimeType();
        if (mime == null || mime.trim().isEmpty()) {
            mime = context.getString(R.string.unknown_mime);
        }

        String size = item.getSizeBytes() >= 0
                ? Formatter.formatShortFileSize(context, item.getSizeBytes())
                : "-";

        String date = item.getLastModifiedMillis() > 0
                ? DateFormat.getDateTimeInstance().format(new Date(item.getLastModifiedMillis()))
                : context.getString(R.string.unknown_date);

        return context.getString(R.string.meta_format, mime, size, date);
    }

    private static class ViewHolder {
        final TextView title;
        final TextView meta;

        ViewHolder(View root) {
            title = root.findViewById(R.id.txtTitle);
            meta = root.findViewById(R.id.txtMeta);
        }
    }
}
