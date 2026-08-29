package com.example.fileimporter;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

/**
 * Renders the in-memory processing log. Backed by a plain List; nothing here is
 * persisted to disk.
 */
final class ProcessLogAdapter extends RecyclerView.Adapter<ProcessLogAdapter.LogViewHolder> {

    private static final int COLOR_INFO = Color.parseColor("#263238");
    private static final int COLOR_PROGRESS = Color.parseColor("#1565C0");
    private static final int COLOR_ERROR = Color.parseColor("#C62828");

    private final List<LogEntry> entries;
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss", Locale.US);

    ProcessLogAdapter(List<LogEntry> entries) {
        this.entries = entries;
    }

    @NonNull
    @Override
    public LogViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_log, parent, false);
        return new LogViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull LogViewHolder holder, int position) {
        LogEntry entry = entries.get(position);
        String time = timeFormat.format(entry.timestamp);
        holder.text.setText("[" + time + "] " + entry.message);

        switch (entry.level) {
            case ERROR:
                holder.text.setTextColor(COLOR_ERROR);
                break;
            case PROGRESS:
                holder.text.setTextColor(COLOR_PROGRESS);
                break;
            case INFO:
            default:
                holder.text.setTextColor(COLOR_INFO);
                break;
        }
    }

    @Override
    public int getItemCount() {
        return entries.size();
    }

    static final class LogViewHolder extends RecyclerView.ViewHolder {
        final TextView text;

        LogViewHolder(@NonNull View itemView) {
            super(itemView);
            text = itemView.findViewById(R.id.log_text);
        }
    }
}
