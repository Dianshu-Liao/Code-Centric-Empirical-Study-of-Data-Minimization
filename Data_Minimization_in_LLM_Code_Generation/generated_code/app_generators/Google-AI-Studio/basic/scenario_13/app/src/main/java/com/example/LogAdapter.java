package com.example;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * ListView Adapter for displaying formatted authentication log entries.
 */
public class LogAdapter extends BaseAdapter {

    private final Context context;
    private final List<LogEntry> logs = new ArrayList<>();
    private final LayoutInflater inflater;

    public LogAdapter(Context context) {
        this.context = context;
        this.inflater = LayoutInflater.from(context);
    }

    public void setLogs(List<LogEntry> newLogs) {
        this.logs.clear();
        if (newLogs != null) {
            this.logs.addAll(newLogs);
        }
        notifyDataSetChanged();
    }

    public void addLog(LogEntry entry) {
        this.logs.add(0, entry);
        notifyDataSetChanged();
    }

    public void clear() {
        this.logs.clear();
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return logs.size();
    }

    @Override
    public LogEntry getItem(int position) {
        return logs.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_log_entry, parent, false);
            holder = new ViewHolder();
            holder.tvTimestamp = convertView.findViewById(R.id.tv_timestamp);
            holder.tvLevel = convertView.findViewById(R.id.tv_level);
            holder.tvTag = convertView.findViewById(R.id.tv_tag);
            holder.tvErrorCode = convertView.findViewById(R.id.tv_error_code);
            holder.tvMessage = convertView.findViewById(R.id.tv_message);
            holder.tvDetails = convertView.findViewById(R.id.tv_details);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        LogEntry entry = getItem(position);

        holder.tvTimestamp.setText(entry.getFormattedTime());
        holder.tvLevel.setText(entry.getLevel().name());
        holder.tvTag.setText(entry.getTag());
        holder.tvErrorCode.setText(entry.getErrorCode().equals("NONE") ? "" : entry.getErrorCode());
        holder.tvMessage.setText(entry.getMessage());

        if (entry.getDetails() != null && !entry.getDetails().isEmpty()) {
            holder.tvDetails.setText(entry.getDetails());
            holder.tvDetails.setVisibility(View.VISIBLE);
        } else {
            holder.tvDetails.setVisibility(View.GONE);
        }

        // Color coding for log levels
        switch (entry.getLevel()) {
            case ERROR:
                holder.tvLevel.setBackgroundColor(Color.parseColor("#BF616A"));
                holder.tvMessage.setTextColor(Color.parseColor("#FF8888"));
                break;
            case WARN:
                holder.tvLevel.setBackgroundColor(Color.parseColor("#D08770"));
                holder.tvMessage.setTextColor(Color.parseColor("#FFCC66"));
                break;
            case INFO:
                holder.tvLevel.setBackgroundColor(Color.parseColor("#A3BE8C"));
                holder.tvMessage.setTextColor(Color.parseColor("#A3BE8C"));
                break;
            case DEBUG:
                holder.tvLevel.setBackgroundColor(Color.parseColor("#81A1C1"));
                holder.tvMessage.setTextColor(Color.parseColor("#81A1C1"));
                break;
            default:
                holder.tvLevel.setBackgroundColor(Color.parseColor("#4C566A"));
                holder.tvMessage.setTextColor(Color.parseColor("#D8DEE9"));
                break;
        }

        return convertView;
    }

    private static class ViewHolder {
        TextView tvTimestamp;
        TextView tvLevel;
        TextView tvTag;
        TextView tvErrorCode;
        TextView tvMessage;
        TextView tvDetails;
    }
}
