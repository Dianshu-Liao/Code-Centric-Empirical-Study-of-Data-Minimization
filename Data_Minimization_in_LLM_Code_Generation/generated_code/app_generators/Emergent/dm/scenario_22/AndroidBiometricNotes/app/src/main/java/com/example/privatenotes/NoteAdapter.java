package com.example.privatenotes;

import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.privatenotes.data.Note;

import java.util.ArrayList;
import java.util.List;

/** RecyclerView adapter rendering decrypted notes (in-memory only). */
public class NoteAdapter extends RecyclerView.Adapter<NoteAdapter.NoteViewHolder> {

    public interface Listener {
        void onOpen(Note note);
        void onRequestDelete(Note note);
    }

    private final List<Note> items = new ArrayList<>();
    private final Listener listener;

    public NoteAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<Note> notes) {
        items.clear();
        items.addAll(notes);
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
        Note note = items.get(position);
        holder.title.setText(note.title.isEmpty() ? "(Untitled)" : note.title);
        holder.preview.setText(note.body);
        holder.date.setText(DateFormat.format("MMM d, yyyy · h:mm a", note.updatedAt));

        holder.itemView.setOnClickListener(v -> listener.onOpen(note));
        holder.itemView.setOnLongClickListener(v -> {
            listener.onRequestDelete(note);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class NoteViewHolder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView preview;
        final TextView date;

        NoteViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.item_title);
            preview = itemView.findViewById(R.id.item_preview);
            date = itemView.findViewById(R.id.item_date);
        }
    }
}
