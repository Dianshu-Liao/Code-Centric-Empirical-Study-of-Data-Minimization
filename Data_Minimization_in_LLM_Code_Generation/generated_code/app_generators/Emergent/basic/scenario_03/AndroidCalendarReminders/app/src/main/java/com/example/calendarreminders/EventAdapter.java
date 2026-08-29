package com.example.calendarreminders;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter that renders the list of upcoming calendar reminders.
 */
public class EventAdapter extends RecyclerView.Adapter<EventAdapter.EventViewHolder> {

    private final List<CalendarEvent> events = new ArrayList<>();

    public void setEvents(List<CalendarEvent> newEvents) {
        events.clear();
        if (newEvents != null) {
            events.addAll(newEvents);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public EventViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_event, parent, false);
        return new EventViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EventViewHolder holder, int position) {
        holder.bind(events.get(position));
    }

    @Override
    public int getItemCount() {
        return events.size();
    }

    static class EventViewHolder extends RecyclerView.ViewHolder {

        private final TextView titleView;
        private final TextView timeView;
        private final TextView relativeView;
        private final TextView locationView;
        private final TextView calendarView;

        EventViewHolder(@NonNull View itemView) {
            super(itemView);
            titleView = itemView.findViewById(R.id.event_title);
            timeView = itemView.findViewById(R.id.event_time);
            relativeView = itemView.findViewById(R.id.event_relative);
            locationView = itemView.findViewById(R.id.event_location);
            calendarView = itemView.findViewById(R.id.event_calendar);
        }

        void bind(CalendarEvent event) {
            titleView.setText(event.getTitle());
            timeView.setText(event.getFormattedStart());
            relativeView.setText(event.getRelativeTime());

            if (TextUtils.isEmpty(event.getLocation())) {
                locationView.setVisibility(View.GONE);
            } else {
                locationView.setVisibility(View.VISIBLE);
                locationView.setText("📍 " + event.getLocation());
            }

            if (TextUtils.isEmpty(event.getCalendarName())) {
                calendarView.setVisibility(View.GONE);
            } else {
                calendarView.setVisibility(View.VISIBLE);
                calendarView.setText(event.getCalendarName());
            }
        }
    }
}
