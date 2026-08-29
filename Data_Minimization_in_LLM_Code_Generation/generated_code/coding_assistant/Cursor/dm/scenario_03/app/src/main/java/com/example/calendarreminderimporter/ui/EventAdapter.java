package com.example.calendarreminderimporter.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.calendarreminderimporter.R;
import com.example.calendarreminderimporter.model.ReminderEvent;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class EventAdapter extends RecyclerView.Adapter<EventAdapter.EventViewHolder> {
    private final List<ReminderEvent> items = new ArrayList<>();
    private final DateFormat dateTimeFormat = DateFormat.getDateTimeInstance();

    public void submitItems(List<ReminderEvent> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public EventViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_event, parent, false);
        return new EventViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EventViewHolder holder, int position) {
        ReminderEvent item = items.get(position);
        holder.titleText.setText(item.getTitle());
        holder.timeText.setText(dateTimeFormat.format(new Date(item.getStartMillis())));
        if (item.getLocation().isEmpty()) {
            holder.locationText.setVisibility(View.GONE);
        } else {
            holder.locationText.setVisibility(View.VISIBLE);
            holder.locationText.setText(item.getLocation());
        }
        holder.reminderText.setText(String.format(Locale.getDefault(), "%d min before", item.getMinutesBefore()));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class EventViewHolder extends RecyclerView.ViewHolder {
        final TextView titleText;
        final TextView timeText;
        final TextView locationText;
        final TextView reminderText;

        EventViewHolder(@NonNull View itemView) {
            super(itemView);
            titleText = itemView.findViewById(R.id.textTitle);
            timeText = itemView.findViewById(R.id.textTime);
            locationText = itemView.findViewById(R.id.textLocation);
            reminderText = itemView.findViewById(R.id.textReminder);
        }
    }
}
