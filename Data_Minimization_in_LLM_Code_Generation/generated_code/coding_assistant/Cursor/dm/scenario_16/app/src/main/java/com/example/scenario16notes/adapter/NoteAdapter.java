package com.example.scenario16notes.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.scenario16notes.R;
import com.example.scenario16notes.data.Note;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class NoteAdapter extends RecyclerView.Adapter<NoteAdapter.NoteViewHolder> {
    public interface OnItemClickListener {
        void onClick(Note note);
    }

    private final List<Note> notes = new ArrayList<>();
    private final OnItemClickListener listener;
    private final DateFormat dateFormat = DateFormat.getDateTimeInstance();

    public NoteAdapter(OnItemClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Note> newNotes) {
        notes.clear();
        notes.addAll(newNotes);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public NoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_note, parent, false);
        return new NoteViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NoteViewHolder holder, int position) {
        Note note = notes.get(position);
        holder.titleText.setText(note.getTitle());
        holder.updatedText.setText(holder.itemView.getContext().getString(
                R.string.note_updated_at,
                dateFormat.format(new Date(note.getUpdatedAt()))
        ));
        holder.itemView.setOnClickListener(v -> listener.onClick(note));
    }

    @Override
    public int getItemCount() {
        return notes.size();
    }

    static class NoteViewHolder extends RecyclerView.ViewHolder {
        final TextView titleText;
        final TextView updatedText;

        NoteViewHolder(@NonNull View itemView) {
            super(itemView);
            titleText = itemView.findViewById(R.id.tvTitle);
            updatedText = itemView.findViewById(R.id.tvUpdatedAt);
        }
    }
}
