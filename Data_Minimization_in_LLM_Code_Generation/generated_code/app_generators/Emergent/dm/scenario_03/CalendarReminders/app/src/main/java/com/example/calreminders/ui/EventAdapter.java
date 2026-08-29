package com.example.calreminders.ui;

import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.calreminders.R;
import com.example.calreminders.model.CalendarEvent;

import java.util.ArrayList;
import java.util.List;

/** RecyclerView adapter that renders the minimal upcoming-event fields. */
public final class EventAdapter extends RecyclerView.Adapter<EventAdapter.EventViewHolder> {

    private final List<CalendarEvent> items = new ArrayList<>();

    public void setItems(List<CalendarEvent> events) {
        items.clear();
        items.addAll(events);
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
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class EventViewHolder extends RecyclerView.ViewHolder {

        private final TextView title;
        private final TextView time;
        private final TextView location;

        EventViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.event_title);
            time = itemView.findViewById(R.id.event_time);
            location = itemView.findViewById(R.id.event_location);
        }

        void bind(CalendarEvent event) {
            title.setText(event.getTitle());

            CharSequence when = DateUtils.formatDateRange(
                    itemView.getContext(),
                    event.getBegin(),
                    event.getEnd(),
                    DateUtils.FORMAT_SHOW_DATE
                            | DateUtils.FORMAT_SHOW_TIME
                            | DateUtils.FORMAT_ABBREV_ALL);
            time.setText(when);

            if (event.getLocation() != null && !event.getLocation().trim().isEmpty()) {
                location.setVisibility(View.VISIBLE);
                location.setText(event.getLocation());
            } else {
                location.setVisibility(View.GONE);
            }
        }
    }
}
