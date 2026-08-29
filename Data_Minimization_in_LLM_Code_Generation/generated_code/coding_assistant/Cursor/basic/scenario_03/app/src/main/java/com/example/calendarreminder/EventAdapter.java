package com.example.calendarreminder;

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

public class EventAdapter extends RecyclerView.Adapter<EventAdapter.EventViewHolder> {
    private final List<CalendarEvent> events = new ArrayList<>();
    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("EEE, MMM d yyyy  HH:mm", Locale.getDefault());

    public void submitList(List<CalendarEvent> newItems) {
        events.clear();
        if (newItems != null) {
            events.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public EventViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(android.R.layout.simple_list_item_2, parent, false);
        return new EventViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EventViewHolder holder, int position) {
        CalendarEvent event = events.get(position);

        String title = event.getTitle();
        if (title == null || title.trim().isEmpty()) {
            title = "(No Title)";
        }
        holder.titleView.setText(title);

        String when = dateFormat.format(new Date(event.getStartMillis()));
        String reminder = event.getReminderMinutes() >= 0
                ? "  •  Reminder: " + event.getReminderMinutes() + " min"
                : "  •  Reminder: none";
        holder.subtitleView.setText(when + reminder);
    }

    @Override
    public int getItemCount() {
        return events.size();
    }

    static class EventViewHolder extends RecyclerView.ViewHolder {
        final TextView titleView;
        final TextView subtitleView;

        EventViewHolder(@NonNull View itemView) {
            super(itemView);
            titleView = itemView.findViewById(android.R.id.text1);
            subtitleView = itemView.findViewById(android.R.id.text2);
        }
    }
}
