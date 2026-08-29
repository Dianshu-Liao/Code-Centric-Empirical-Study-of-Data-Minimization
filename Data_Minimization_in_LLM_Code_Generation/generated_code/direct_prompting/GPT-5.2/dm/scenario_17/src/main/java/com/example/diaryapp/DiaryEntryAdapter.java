package com.example.diaryapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.diaryapp.data.DiaryEntry;
import com.google.android.material.button.MaterialButton;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class DiaryEntryAdapter extends RecyclerView.Adapter<DiaryEntryAdapter.VH> {

    public interface Listener {
        void onDeleteClicked(DiaryEntry entry);
    }

    private final Listener listener;
    private final List<DiaryEntry> items = new ArrayList<>();
    private final DateFormat dateFormat = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);

    public DiaryEntryAdapter(Listener listener) {
        this.listener = listener;
        setHasStableIds(true);
    }

    public void submit(List<DiaryEntry> newItems) {
        items.clear();
        if (newItems != null) items.addAll(newItems);
        notifyDataSetChanged();
    }

    @Override
    public long getItemId(int position) {
        return items.get(position).id;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_entry, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        DiaryEntry e = items.get(position);

        h.dateText.setText(dateFormat.format(new Date(e.createdAtEpochMs)));

        if (e.mood == null || e.mood.trim().isEmpty()) {
            h.moodText.setVisibility(View.GONE);
        } else {
            h.moodText.setVisibility(View.VISIBLE);
            h.moodText.setText("Mood: " + e.mood);
        }

        h.bodyText.setText(e.body);

        h.deleteButton.setOnClickListener(v -> listener.onDeleteClicked(e));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView dateText;
        final TextView moodText;
        final TextView bodyText;
        final MaterialButton deleteButton;

        VH(@NonNull View itemView) {
            super(itemView);
            dateText = itemView.findViewById(R.id.dateText);
            moodText = itemView.findViewById(R.id.moodText);
            bodyText = itemView.findViewById(R.id.bodyText);
            deleteButton = itemView.findViewById(R.id.deleteButton);
        }
    }
}
