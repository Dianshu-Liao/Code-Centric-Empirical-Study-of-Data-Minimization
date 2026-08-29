package com.example.apilogger.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.apilogger.R;
import com.example.apilogger.model.ApiLogEntry;

import java.util.ArrayList;
import java.util.List;

public class LogAdapter extends RecyclerView.Adapter<LogAdapter.ViewHolder> {

    private final List<ApiLogEntry> logs = new ArrayList<>();
    private final OnLogClickListener listener;

    public interface OnLogClickListener {
        void onLogClick(ApiLogEntry entry);
    }

    public LogAdapter(OnLogClickListener listener) {
        this.listener = listener;
    }

    public void setLogs(List<ApiLogEntry> logs) {
        this.logs.clear();
        this.logs.addAll(logs);
        notifyDataSetChanged();
    }

    public void addLog(ApiLogEntry entry) {
        logs.add(0, entry); // newest first
        notifyItemInserted(0);
    }

    public void clear() {
        int size = logs.size();
        logs.clear();
        notifyItemRangeRemoved(0, size);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_log, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(logs.get(position));
    }

    @Override
    public int getItemCount() {
        return logs.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final TextView summaryText;
        private final TextView timestampText;
        private final TextView badgeText;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            summaryText = itemView.findViewById(R.id.log_summary);
            timestampText = itemView.findViewById(R.id.log_timestamp);
            badgeText = itemView.findViewById(R.id.log_badge);

            itemView.setOnClickListener(v -> {
                int pos = getAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && listener != null) {
                    listener.onLogClick(logs.get(pos));
                }
            });
        }

        void bind(ApiLogEntry entry) {
            summaryText.setText(entry.getSummary());
            timestampText.setText(entry.getFormattedTimestamp());

            switch (entry.getLogType()) {
                case REQUEST:
                    badgeText.setText("REQ");
                    badgeText.setBackgroundColor(0xFF2196F3); // blue
                    break;
                case RESPONSE:
                    badgeText.setText(entry.getResponseCode() >= 400 ? "ERR" : "OK");
                    badgeText.setBackgroundColor(
                            entry.getResponseCode() >= 400 ? 0xFFF44336 : 0xFF4CAF50);
                    break;
                case ERROR:
                    badgeText.setText("FAIL");
                    badgeText.setBackgroundColor(0xFFFF5722);
                    break;
            }
        }
    }
}
