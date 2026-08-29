package com.example.filelogger;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * Renders {@link LogEntry} items into the RecyclerView, colour-coded by {@link LogLevel}.
 */
public class LogAdapter extends RecyclerView.Adapter<LogAdapter.LogViewHolder> {

    private final List<LogEntry> entries;

    public LogAdapter(List<LogEntry> entries) {
        this.entries = entries;
    }

    @NonNull
    @Override
    public LogViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_log, parent, false);
        return new LogViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LogViewHolder holder, int position) {
        LogEntry entry = entries.get(position);
        String line = "[" + entry.getFormattedTime() + "] "
                + entry.getLevel().name() + ": " + entry.getMessage();
        holder.text.setText(line);
        holder.text.setTextColor(colorFor(entry.getLevel()));
    }

    @Override
    public int getItemCount() {
        return entries.size();
    }

    private int colorFor(LogLevel level) {
        switch (level) {
            case ERROR:
                return Color.parseColor("#D32F2F");
            case SUCCESS:
                return Color.parseColor("#2E7D32");
            case PROGRESS:
                return Color.parseColor("#1565C0");
            case INFO:
            default:
                return Color.parseColor("#37474F");
        }
    }

    static class LogViewHolder extends RecyclerView.ViewHolder {
        final TextView text;

        LogViewHolder(@NonNull View itemView) {
            super(itemView);
            text = itemView.findViewById(R.id.logText);
        }
    }
}
