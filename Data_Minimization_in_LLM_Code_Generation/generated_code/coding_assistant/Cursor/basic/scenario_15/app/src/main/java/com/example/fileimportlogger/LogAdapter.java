package com.example.fileimportlogger;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class LogAdapter extends RecyclerView.Adapter<LogAdapter.LogViewHolder> {
    private final List<LogMessage> items = new ArrayList<>();

    public void add(LogMessage message) {
        items.add(message);
        notifyItemInserted(items.size() - 1);
    }

    public void clear() {
        items.clear();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public LogViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        Context context = parent.getContext();
        TextView textView = new TextView(context);
        textView.setLayoutParams(new RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        int padding = dp(context, 8);
        textView.setPadding(padding, padding, padding, padding);
        textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        return new LogViewHolder(textView);
    }

    @Override
    public void onBindViewHolder(@NonNull LogViewHolder holder, int position) {
        LogMessage message = items.get(position);
        String text = String.format(
                Locale.getDefault(),
                "[%s] [%s] %s",
                message.getFormattedTime(),
                message.getLevel().name(),
                message.getMessage()
        );
        holder.textView.setText(text);
        styleByLevel(holder.textView, message.getLevel());
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private void styleByLevel(TextView textView, LogMessage.Level level) {
        if (level == LogMessage.Level.ERROR) {
            textView.setTextColor(Color.parseColor("#C62828"));
            textView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        } else if (level == LogMessage.Level.PROGRESS) {
            textView.setTextColor(Color.parseColor("#1565C0"));
            textView.setTypeface(Typeface.MONOSPACE, Typeface.NORMAL);
        } else {
            textView.setTextColor(Color.parseColor("#2E7D32"));
            textView.setTypeface(Typeface.MONOSPACE, Typeface.NORMAL);
        }
    }

    private int dp(Context context, int value) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value,
                context.getResources().getDisplayMetrics()
        );
    }

    static class LogViewHolder extends RecyclerView.ViewHolder {
        private final TextView textView;

        LogViewHolder(@NonNull View itemView) {
            super(itemView);
            this.textView = (TextView) itemView;
        }
    }
}
