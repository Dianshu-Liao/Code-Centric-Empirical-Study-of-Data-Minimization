package com.calendarreminder.app;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class EventAdapter extends RecyclerView.Adapter<EventAdapter.ViewHolder> {

    private final List<CalendarEvent> events;
    private final SimpleDateFormat dateFormat;
    private final SimpleDateFormat timeFormat;

    public EventAdapter() {
        this.events = new ArrayList<>();
        this.dateFormat = new SimpleDateFormat("EEE, MMM d", Locale.getDefault());
        this.timeFormat = new SimpleDateFormat("h:mm a", Locale.getDefault());
    }

    public void setEvents(@NonNull List<CalendarEvent> newEvents) {
        events.clear();
        events.addAll(newEvents);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_event, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        CalendarEvent event = events.get(position);
        holder.titleText.setText(event.getTitle());

        Date startDate = new Date(event.getStartTimeMillis());
        holder.dateText.setText(dateFormat.format(startDate));
        holder.timeText.setText(timeFormat.format(startDate));

        String location = event.getLocation();
        if (location != null && !location.isEmpty()) {
            holder.locationText.setVisibility(View.VISIBLE);
            holder.locationText.setText(location);
        } else {
            holder.locationText.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return events.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView titleText;
        final TextView dateText;
        final TextView timeText;
        final TextView locationText;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            titleText = itemView.findViewById(R.id.event_title);
            dateText = itemView.findViewById(R.id.event_date);
            timeText = itemView.findViewById(R.id.event_time);
            locationText = itemView.findViewById(R.id.event_location);
        }
    }
}
