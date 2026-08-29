package com.example.calendarreminders;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public final class EventAdapter extends RecyclerView.Adapter<EventAdapter.VH> {

    private final List<CalendarEvent> items = new ArrayList<>();

    public void submit(@NonNull List<CalendarEvent> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.row_event, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        CalendarEvent e = items.get(position);
        holder.title.setText(e.title);
        holder.time.setText(TimeFormat.formatRange(holder.itemView.getContext(), e.beginMillis, e.endMillis, e.allDay));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class VH extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView time;

        VH(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.titleText);
            time = itemView.findViewById(R.id.timeText);
        }
    }
}
