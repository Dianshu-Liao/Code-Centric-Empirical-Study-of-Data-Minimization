package com.example.scenario15;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ProcessingLogAdapter extends RecyclerView.Adapter<ProcessingLogAdapter.LogViewHolder> {

    private final List<LogEntry> entries = new ArrayList<>();

    @NonNull
    @Override
    public LogViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_log_entry, parent, false);
        return new LogViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LogViewHolder holder, int position) {
        LogEntry entry = entries.get(position);
        holder.messageText.setText(entry.getMessage());
        holder.timeText.setText(formatTime(entry.getTimestampMs()));

        if (entry.getLevel() == LogEntry.Level.ERROR) {
            holder.levelText.setText(R.string.log_level_error);
            holder.levelText.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.errorColor));
        } else {
            holder.levelText.setText(R.string.log_level_info);
            holder.levelText.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.infoColor));
        }
    }

    @Override
    public int getItemCount() {
        return entries.size();
    }

    public void addEntry(LogEntry entry) {
        entries.add(entry);
        notifyItemInserted(entries.size() - 1);
    }

    private String formatTime(long timestampMs) {
        DateFormat dateFormat = DateFormat.getTimeInstance(DateFormat.MEDIUM, Locale.getDefault());
        return dateFormat.format(new Date(timestampMs));
    }

    static class LogViewHolder extends RecyclerView.ViewHolder {
        final TextView levelText;
        final TextView messageText;
        final TextView timeText;

        LogViewHolder(@NonNull View itemView) {
            super(itemView);
            levelText = itemView.findViewById(R.id.logLevelText);
            messageText = itemView.findViewById(R.id.logMessageText);
            timeText = itemView.findViewById(R.id.logTimeText);
        }
    }
}
