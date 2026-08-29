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

public class EventAdapter extends RecyclerView.Adapter<EventAdapter.EventViewHolder> {

    public interface OnEventClickListener {
        void onEventClick(CalendarEvent event);
        void onEventLongClick(CalendarEvent event);
    }

    private List<CalendarEvent> eventsList;
    private final OnEventClickListener listener;

    public EventAdapter(List<CalendarEvent> eventsList, OnEventClickListener listener) {
        this.eventsList = eventsList != null ? eventsList : new ArrayList<>();
        this.listener = listener;
    }

    public void updateData(List<CalendarEvent> newEvents) {
        this.eventsList = newEvents != null ? newEvents : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public EventViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_calendar_event, parent, false);
        return new EventViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EventViewHolder holder, int position) {
        CalendarEvent event = eventsList.get(position);
        holder.bind(event, listener);
    }

    @Override
    public int getItemCount() {
        return eventsList.size();
    }

    static class EventViewHolder extends RecyclerView.ViewHolder {
        private final View viewCategoryIndicator;
        private final TextView tvEventTitle;
        private final TextView tvBadgeReminder;
        private final TextView tvEventTime;
        private final TextView tvEventLocation;
        private final TextView tvEventDescription;
        private final TextView tvCalendarSource;

        public EventViewHolder(@NonNull View itemView) {
            super(itemView);
            viewCategoryIndicator = itemView.findViewById(R.id.viewCategoryIndicator);
            tvEventTitle = itemView.findViewById(R.id.tvEventTitle);
            tvBadgeReminder = itemView.findViewById(R.id.tvBadgeReminder);
            tvEventTime = itemView.findViewById(R.id.tvEventTime);
            tvEventLocation = itemView.findViewById(R.id.tvEventLocation);
            tvEventDescription = itemView.findViewById(R.id.tvEventDescription);
            tvCalendarSource = itemView.findViewById(R.id.tvCalendarSource);
        }

        public void bind(final CalendarEvent event, final OnEventClickListener listener) {
            tvEventTitle.setText(event.getTitle());
            tvEventTime.setText(event.getFormattedDate() + " • " + event.getFormattedTime());

            if (event.getLocation() != null && !event.getLocation().trim().isEmpty()) {
                tvEventLocation.setText("📍 " + event.getLocation());
                tvEventLocation.setVisibility(View.VISIBLE);
            } else {
                tvEventLocation.setVisibility(View.GONE);
            }

            if (event.getDescription() != null && !event.getDescription().trim().isEmpty()) {
                tvEventDescription.setText(event.getDescription());
                tvEventDescription.setVisibility(View.VISIBLE);
            } else {
                tvEventDescription.setVisibility(View.GONE);
            }

            tvCalendarSource.setText("📅 " + event.getCalendarName());

            if (event.isReminder()) {
                tvBadgeReminder.setVisibility(View.VISIBLE);
                tvBadgeReminder.setText("REMINDER (" + event.getReminderMinutesBefore() + "m prior)");
                viewCategoryIndicator.setBackgroundColor(Color.parseColor("#FF6F00")); // Orange indicator
            } else {
                tvBadgeReminder.setVisibility(View.GONE);
                viewCategoryIndicator.setBackgroundColor(Color.parseColor("#6200EE")); // Purple indicator
            }

            itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) {
                        listener.onEventClick(event);
                    }
                }
            });

            itemView.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    if (listener != null) {
                        listener.onEventLongClick(event);
                        return true;
                    }
                    return false;
                }
            });
        }
    }
}
