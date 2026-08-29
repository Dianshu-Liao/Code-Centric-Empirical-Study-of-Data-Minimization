package com.example.fileprocessor;

import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class LogAdapter extends RecyclerView.Adapter<LogAdapter.LogViewHolder> {

    private final List<LogEntry> entries = new ArrayList<>();
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss.SSS", Locale.US);

    public void addEntry(LogEntry entry) {
        entries.add(entry);
        notifyItemInserted(entries.size() - 1);
    }

    public void clear() {
        int size = entries.size();
        entries.clear();
        notifyItemRangeRemoved(0, size);
    }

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
        holder.bind(entry, timeFormat.format(new Date(entry.getTimestamp())));
    }

    @Override
    public int getItemCount() {
        return entries.size();
    }

    static class LogViewHolder extends RecyclerView.ViewHolder {

        private final TextView timeText;
        private final TextView levelBadge;
        private final TextView messageText;
        private final ProgressBar progressBar;

        LogViewHolder(@NonNull View itemView) {
            super(itemView);
            timeText = itemView.findViewById(R.id.time_text);
            levelBadge = itemView.findViewById(R.id.level_badge);
            messageText = itemView.findViewById(R.id.message_text);
            progressBar = itemView.findViewById(R.id.progress_bar);
        }

        void bind(LogEntry entry, String formattedTime) {
            timeText.setText(formattedTime);

            int colorRes;
            switch (entry.getLevel()) {
                case ERROR:
                    colorRes = R.color.log_error;
                    break;
                case WARNING:
                    colorRes = R.color.log_warning;
                    break;
                case SUCCESS:
                    colorRes = R.color.log_success;
                    break;
                case PROGRESS:
                    colorRes = R.color.log_progress;
                    break;
                default:
                    colorRes = R.color.log_info;
                    break;
            }

            levelBadge.setText(entry.getLevel().name());
            levelBadge.setTextColor(ContextCompat.getColor(itemView.getContext(), colorRes));

            messageText.setText(entry.getMessage());

            if (entry.getLevel() == LogEntry.Level.ERROR) {
                messageText.setTypeface(null, Typeface.BOLD);
            } else {
                messageText.setTypeface(null, Typeface.NORMAL);
            }

            if (entry.hasProgress()) {
                progressBar.setVisibility(View.VISIBLE);
                progressBar.setProgress(entry.getProgress());
            } else {
                progressBar.setVisibility(View.GONE);
            }
        }
    }
}
