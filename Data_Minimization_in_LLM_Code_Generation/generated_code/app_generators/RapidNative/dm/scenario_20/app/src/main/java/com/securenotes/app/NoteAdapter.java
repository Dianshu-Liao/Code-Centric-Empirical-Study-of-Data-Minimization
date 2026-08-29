package com.securenotes.app;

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

/**
 * RecyclerView adapter for the notes list.
 * Displays only metadata — never the decrypted note content.
 */
public class NoteAdapter extends RecyclerView.Adapter<NoteAdapter.ViewHolder> {

    private final List<Note> notes = new ArrayList<>();
    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("MMM dd, yyyy  HH:mm", Locale.getDefault());
    private OnNoteClickListener listener;

    public interface OnNoteClickListener {
        void onNoteClick(Note note);
        void onNoteDelete(Note note);
    }

    public void setOnNoteClickListener(OnNoteClickListener listener) {
        this.listener = listener;
    }

    public void replaceAll(List<Note> newNotes) {
        notes.clear();
        notes.addAll(newNotes);
        notifyDataSetChanged();
    }

    public void removeNote(Note note) {
        int index = notes.indexOf(note);
        if (index >= 0) {
            notes.remove(index);
            notifyItemRemoved(index);
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_note, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(notes.get(position));
    }

    @Override
    public int getItemCount() {
        return notes.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {

        private final TextView noteIdText;
        private final TextView timestampText;
        private final TextView expiryText;
        private final View deleteButton;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            noteIdText   = itemView.findViewById(R.id.text_note_id);
            timestampText = itemView.findViewById(R.id.text_timestamp);
            expiryText    = itemView.findViewById(R.id.text_expiry);
            deleteButton  = itemView.findViewById(R.id.button_delete);
        }

        void bind(Note note) {
            // Show only the first 8 chars of the ID — never reveal the full internal identifier
            String shortId = note.getId().length() > 8
                    ? note.getId().substring(0, 8) + "…"
                    : note.getId();
            noteIdText.setText(shortId);

            String created = dateFormat.format(new Date(note.getCreatedAtEpochMs()));
            timestampText.setText(created);

            if (note.getExpiresAtEpochMs() > 0) {
                String expiry = dateFormat.format(new Date(note.getExpiresAtEpochMs()));
                expiryText.setText("Expires: " + expiry);
                expiryText.setVisibility(View.VISIBLE);
            } else {
                expiryText.setVisibility(View.GONE);
            }

            itemView.setOnClickListener(v -> {
                if (listener != null) listener.onNoteClick(note);
            });

            deleteButton.setOnClickListener(v -> {
                if (listener != null) listener.onNoteDelete(note);
            });
        }
    }
}
