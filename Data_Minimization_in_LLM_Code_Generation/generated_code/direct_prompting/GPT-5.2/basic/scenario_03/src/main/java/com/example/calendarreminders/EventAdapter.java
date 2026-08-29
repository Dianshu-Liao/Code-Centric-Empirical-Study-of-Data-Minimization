package com.example.calendarreminders;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class EventAdapter extends RecyclerView.Adapter<EventAdapter.VH> {

    private final List<CalendarEvent> items = new ArrayList<>();

    public void submitList(List<CalendarEvent> newItems) {
        items.clear();
        if (newItems != null) items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_event, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        CalendarEvent e = items.get(position);

        holder.title.setText(e.title);
        holder.time.setText(TimeUtils.formatEventTime(holder.itemView.getContext(), e.startMillis, e.endMillis, e.allDay));

        if (e.location != null && !e.location.trim().isEmpty()) {
            holder.location.setVisibility(View.VISIBLE);
            holder.location.setText(e.location);
        } else {
            holder.location.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView time;
        final TextView location;

        VH(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.titleText);
            time = itemView.findViewById(R.id.timeText);
            location = itemView.findViewById(R.id.locationText);
        }
    }
}
