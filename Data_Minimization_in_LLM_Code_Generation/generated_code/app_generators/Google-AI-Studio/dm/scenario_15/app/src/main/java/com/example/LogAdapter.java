package com.example;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView Adapter displaying log messages with distinct level colors.
 */
public class LogAdapter extends RecyclerView.Adapter<LogAdapter.LogViewHolder> {

    private final List<LogEntry> allLogs = new ArrayList<>();
    private final List<LogEntry> filteredLogs = new ArrayList<>();
    private LogLevel activeFilter = null; // null means show ALL

    @NonNull
    @Override
    public LogViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_log, parent, false);
        return new LogViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LogViewHolder holder, int position) {
        LogEntry entry = filteredLogs.get(position);
        holder.tvTime.setText(entry.getFormattedTime());
        holder.tvMessage.setText(entry.getMessage());
        holder.tvLevel.setText(entry.getLevel().name());

        // Dynamic badge color coding based on level
        switch (entry.getLevel()) {
            case ERROR:
                holder.tvLevel.setBackgroundColor(Color.parseColor("#D32F2F")); // Red
                break;
            case WARNING:
                holder.tvLevel.setBackgroundColor(Color.parseColor("#F57C00")); // Orange
                break;
            case PROGRESS:
                holder.tvLevel.setBackgroundColor(Color.parseColor("#388E3C")); // Green
                break;
            case INFO:
            default:
                holder.tvLevel.setBackgroundColor(Color.parseColor("#1976D2")); // Blue
                break;
        }
    }

    @Override
    public int getItemCount() {
        return filteredLogs.size();
    }

    public void setLogs(List<LogEntry> newLogs) {
        allLogs.clear();
        if (newLogs != null) {
            allLogs.addAll(newLogs);
        }
        applyFilter();
    }

    public void addLog(LogEntry entry) {
        if (entry != null) {
            allLogs.add(entry);
            if (activeFilter == null || entry.getLevel() == activeFilter) {
                filteredLogs.add(entry);
                notifyItemInserted(filteredLogs.size() - 1);
            }
        }
    }

    public void clear() {
        allLogs.clear();
        filteredLogs.clear();
        notifyDataSetChanged();
    }

    public void filterByLevel(LogLevel filterLevel) {
        this.activeFilter = filterLevel;
        applyFilter();
    }

    private void applyFilter() {
        filteredLogs.clear();
        if (activeFilter == null) {
            filteredLogs.addAll(allLogs);
        } else {
            for (LogEntry entry : allLogs) {
                if (entry.getLevel() == activeFilter) {
                    filteredLogs.add(entry);
                }
            }
        }
        notifyDataSetChanged();
    }

    static class LogViewHolder extends RecyclerView.ViewHolder {
        final TextView tvLevel;
        final TextView tvTime;
        final TextView tvMessage;

        LogViewHolder(@NonNull View itemView) {
            super(itemView);
            tvLevel = itemView.findViewById(R.id.tv_log_level);
            tvTime = itemView.findViewById(R.id.tv_log_time);
            tvMessage = itemView.findViewById(R.id.tv_log_message);
        }
    }
}
