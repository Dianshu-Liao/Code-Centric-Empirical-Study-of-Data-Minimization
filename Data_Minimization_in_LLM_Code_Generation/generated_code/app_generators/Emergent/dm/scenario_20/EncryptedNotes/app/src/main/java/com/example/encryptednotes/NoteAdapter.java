package com.example.encryptednotes;

import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.encryptednotes.data.Note;

import java.util.ArrayList;
import java.util.List;

/** RecyclerView adapter rendering decrypted note titles + last-updated time. */
public class NoteAdapter extends RecyclerView.Adapter<NoteAdapter.NoteViewHolder> {

    public interface OnNoteClick {
        void onClick(long id);
    }

    private final List<Note> items = new ArrayList<>();
    private final OnNoteClick clickListener;

    public NoteAdapter(OnNoteClick clickListener) {
        this.clickListener = clickListener;
    }

    public void submit(List<Note> notes) {
        items.clear();
        items.addAll(notes);
        notifyDataSetChanged();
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
        Note note = items.get(position);
        holder.title.setText(note.title);
        holder.subtitle.setText(DateUtils.getRelativeTimeSpanString(note.updatedAt));
        holder.itemView.setOnClickListener(v -> clickListener.onClick(note.id));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class NoteViewHolder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView subtitle;

        NoteViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.item_title);
            subtitle = itemView.findViewById(R.id.item_subtitle);
        }
    }
}
