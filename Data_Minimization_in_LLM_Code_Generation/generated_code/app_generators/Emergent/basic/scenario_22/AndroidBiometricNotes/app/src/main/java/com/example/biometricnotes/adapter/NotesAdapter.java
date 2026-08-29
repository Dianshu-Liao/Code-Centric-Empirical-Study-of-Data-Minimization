package com.example.biometricnotes.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.biometricnotes.R;
import com.example.biometricnotes.data.Note;

import java.text.DateFormat;
import java.util.Date;

/**
 * RecyclerView adapter for displaying notes using DiffUtil.
 */
public class NotesAdapter extends ListAdapter<Note, NotesAdapter.NoteViewHolder> {

    public interface OnNoteActionListener {
        void onNoteClicked(Note note);
        void onNoteDeleteRequested(Note note);
    }

    private final OnNoteActionListener listener;

    public NotesAdapter(OnNoteActionListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    private static final DiffUtil.ItemCallback<Note> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<Note>() {
                @Override
                public boolean areItemsTheSame(@NonNull Note oldItem, @NonNull Note newItem) {
                    return oldItem.getId() == newItem.getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull Note oldItem, @NonNull Note newItem) {
                    return oldItem.getTitle().equals(newItem.getTitle())
                            && equalsNullable(oldItem.getContent(), newItem.getContent())
                            && oldItem.getUpdatedAt() == newItem.getUpdatedAt();
                }

                private boolean equalsNullable(String a, String b) {
                    return a == null ? b == null : a.equals(b);
                }
            };

    @NonNull
    @Override
    public NoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_note, parent, false);
        return new NoteViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NoteViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    class NoteViewHolder extends RecyclerView.ViewHolder {

        private final TextView titleView;
        private final TextView previewView;
        private final TextView dateView;
        private final ImageButton deleteButton;

        NoteViewHolder(@NonNull View itemView) {
            super(itemView);
            titleView = itemView.findViewById(R.id.note_title);
            previewView = itemView.findViewById(R.id.note_preview);
            dateView = itemView.findViewById(R.id.note_date);
            deleteButton = itemView.findViewById(R.id.note_delete);
        }

        void bind(final Note note) {
            titleView.setText(note.getTitle());
            previewView.setText(note.getContent());

            DateFormat df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
            dateView.setText(df.format(new Date(note.getUpdatedAt())));

            itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) {
                        listener.onNoteClicked(note);
                    }
                }
            });

            deleteButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) {
                        listener.onNoteDeleteRequested(note);
                    }
                }
            });
        }
    }
}
