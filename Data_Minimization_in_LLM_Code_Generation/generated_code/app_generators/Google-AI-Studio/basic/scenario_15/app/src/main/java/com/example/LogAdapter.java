package com.example;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.List;

public class LogAdapter extends ArrayAdapter<LogEntry> {

    public LogAdapter(@NonNull Context context, @NonNull List<LogEntry> objects) {
        super(context, 0, objects);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.item_log_entry, parent, false);
        }

        LogEntry item = getItem(position);
        if (item != null) {
            TextView tvBadge = convertView.findViewById(R.id.tv_log_badge);
            TextView tvTime = convertView.findViewById(R.id.tv_log_time);
            TextView tvMessage = convertView.findViewById(R.id.tv_log_message);
            TextView tvDetails = convertView.findViewById(R.id.tv_log_details);

            tvBadge.setText(item.getLevel().getLabel());
            tvBadge.setBackgroundColor(item.getLevel().getColor());
            tvTime.setText(item.getFormattedTime());
            tvMessage.setText(item.getMessage());

            if (item.getDetails() != null && !item.getDetails().isEmpty()) {
                tvDetails.setVisibility(View.VISIBLE);
                tvDetails.setText(item.getDetails());
            } else {
                tvDetails.setVisibility(View.GONE);
            }
        }

        return convertView;
    }
}
