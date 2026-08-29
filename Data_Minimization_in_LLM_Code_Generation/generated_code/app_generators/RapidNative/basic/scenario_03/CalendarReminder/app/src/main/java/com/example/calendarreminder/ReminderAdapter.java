package com.example.calendarreminder;

import android.graphics.PorterDuff;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter that renders a list of CalendarEvent items as upcoming reminders.
 */
public class ReminderAdapter extends RecyclerView.Adapter<ReminderAdapter.ViewHolder> {

    private List<CalendarEvent> events = new ArrayList<>();

    public void setEvents(List<CalendarEvent> events) {
        this.events = events != null ? events : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_reminder, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(events.get(position));
    }

    @Override
    public int getItemCount() {
        return events.size();
    }

    // ------- ViewHolder -------

    static class ViewHolder extends RecyclerView.ViewHolder {

        private final View colorDot;
        private final TextView tvTitle;
        private final TextView tvTime;
        private final TextView tvRelative;
        private final TextView tvLocation;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            colorDot = itemView.findViewById(R.id.color_dot);
            tvTitle = itemView.findViewById(R.id.tv_title);
            tvTime = itemView.findViewById(R.id.tv_time);
            tvRelative = itemView.findViewById(R.id.tv_relative);
            tvLocation = itemView.findViewById(R.id.tv_location);
        }

        void bind(CalendarEvent event) {
            // Title — fallback for empty titles
            String title = event.getTitle();
            tvTitle.setText(title != null && !title.isEmpty() ? title : "(No title)");

            // Formatted start time
            tvTime.setText(event.getFormattedStartTime());

            // Relative "in X min / X days"
            tvRelative.setText(event.getRelativeTime());

            // Location (hide row if empty)
            String location = event.getLocation();
            if (location != null && !location.isEmpty()) {
                tvLocation.setText(location);
                tvLocation.setVisibility(View.VISIBLE);
            } else {
                tvLocation.setVisibility(View.GONE);
            }

            // Color dot tinted per-calendar
            try {
                colorDot.getBackground().setColorFilter(event.getColor(), PorterDuff.Mode.SRC_IN);
            } catch (Exception ignored) {
                // fallback if background is not a drawable (shouldn't happen)
            }
        }
    }
}
