package com.notes.app.adapter;

import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.notes.app.R;
import com.notes.app.data.Note;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class NoteAdapter extends RecyclerView.Adapter<NoteAdapter.NoteViewHolder> {

    private List<Note> notes = new ArrayList<>();
    private OnNoteClickListener listener;
    private OnNoteLongClickListener longClickListener;

    public interface OnNoteClickListener {
        void onNoteClick(Note note);
    }

    public interface OnNoteLongClickListener {
        void onNoteLongClick(Note note);
    }

    public void setOnNoteClickListener(OnNoteClickListener listener) {
        this.listener = listener;
    }

    public void setOnNoteLongClickListener(OnNoteLongClickListener listener) {
        this.longClickListener = listener;
    }

    @NonNull
    @Override
    public NoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_note, parent, false);
        return new NoteViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NoteViewHolder holder, int position) {
        Note note = notes.get(position);
        holder.bind(note, listener, longClickListener);
    }

    @Override
    public int getItemCount() {
        return notes.size();
    }

    public void setNotes(List<Note> notes) {
        this.notes = notes;
        notifyDataSetChanged();
    }

    static class NoteViewHolder extends RecyclerView.ViewHolder {

        private final View cardView;
        private final TextView titleText;
        private final TextView contentText;
        private final TextView dateText;
        private final View pinIndicator;

        NoteViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.note_card);
            titleText = itemView.findViewById(R.id.note_title);
            contentText = itemView.findViewById(R.id.note_content);
            dateText = itemView.findViewById(R.id.note_date);
            pinIndicator = itemView.findViewById(R.id.pin_indicator);
        }

        void bind(Note note, OnNoteClickListener clickListener, OnNoteLongClickListener longClickListener) {
            titleText.setText(note.getTitle().isEmpty() ? "Untitled" : note.getTitle());
            String content = note.getContent();
            if (content.length() > 150) {
                content = content.substring(0, 150) + "...";
            }
            contentText.setText(content);
            contentText.setVisibility(content.isEmpty() ? View.GONE : View.VISIBLE);

            dateText.setText(formatDate(note.getUpdatedAt()));
            pinIndicator.setVisibility(note.isPinned() ? View.VISIBLE : View.GONE);

            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(24f);
            bg.setColor(note.getColor());
            cardView.setBackground(bg);

            itemView.setOnClickListener(v -> {
                if (clickListener != null) clickListener.onNoteClick(note);
            });

            itemView.setOnLongClickListener(v -> {
                if (longClickListener != null) {
                    longClickListener.onNoteLongClick(note);
                    return true;
                }
                return false;
            });
        }

        private String formatDate(long timestamp) {
            long now = System.currentTimeMillis();
            long diff = now - timestamp;
            long minutes = diff / (1000 * 60);
            long hours = diff / (1000 * 60 * 60);
            long days = diff / (1000 * 60 * 60 * 24);

            if (minutes < 1) return "Just now";
            if (minutes < 60) return minutes + "m ago";
            if (hours < 24) return hours + "h ago";
            if (days < 7) return days + "d ago";

            SimpleDateFormat sdf = new SimpleDateFormat("MMM d", Locale.getDefault());
            return sdf.format(new Date(timestamp));
        }
    }
}
