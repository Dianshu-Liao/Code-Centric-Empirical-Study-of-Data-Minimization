package com.example.securenotes.ui;

import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.securenotes.R;
import com.example.securenotes.data.Note;

import java.util.ArrayList;
import java.util.List;

public final class NotesAdapter extends RecyclerView.Adapter<NotesAdapter.NoteViewHolder> {

    public interface OnNoteClick {
        void onClick(Note note);
    }

    private final List<Note> notes = new ArrayList<>();
    private final OnNoteClick listener;

    public NotesAdapter(OnNoteClick listener) {
        this.listener = listener;
    }

    public void submit(List<Note> data) {
        notes.clear();
        notes.addAll(data);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public NoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_note, parent, false);
        return new NoteViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull NoteViewHolder holder, int position) {
        Note note = notes.get(position);
        holder.title.setText(note.title.isEmpty() ? "(untitled)" : note.title);
        holder.snippet.setText(note.body);
        holder.date.setText(DateUtils.getRelativeTimeSpanString(note.updatedAt));
        holder.itemView.setOnClickListener(v -> listener.onClick(note));
    }

    @Override
    public int getItemCount() {
        return notes.size();
    }

    static final class NoteViewHolder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView snippet;
        final TextView date;

        NoteViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.item_title);
            snippet = itemView.findViewById(R.id.item_snippet);
            date = itemView.findViewById(R.id.item_date);
        }
    }
}
