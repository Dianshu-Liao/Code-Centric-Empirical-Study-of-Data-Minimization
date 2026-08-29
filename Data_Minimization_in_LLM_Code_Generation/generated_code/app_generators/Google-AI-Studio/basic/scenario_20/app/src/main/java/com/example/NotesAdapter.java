package com.example;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class NotesAdapter extends RecyclerView.Adapter<NotesAdapter.NoteViewHolder> {

    public interface OnNoteClickListener {
        void onNoteClick(Note note);
        void onDeleteClick(Note note);
    }

    private List<Note> notes = new ArrayList<>();
    private final EncryptionManager encryptionManager;
    private final OnNoteClickListener listener;

    public NotesAdapter(EncryptionManager encryptionManager, OnNoteClickListener listener) {
        this.encryptionManager = encryptionManager;
        this.listener = listener;
    }

    public void setNotes(List<Note> notes) {
        this.notes = notes != null ? notes : new ArrayList<>();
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
        holder.bind(note, encryptionManager, listener);
    }

    @Override
    public int getItemCount() {
        return notes.size();
    }

    static class NoteViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvNoteTitle;
        private final TextView tvDecryptedContent;
        private final TextView tvNoteDate;
        private final TextView tvRawEncrypted;
        private final ImageButton btnDelete;

        public NoteViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNoteTitle = itemView.findViewById(R.id.tvNoteTitle);
            tvDecryptedContent = itemView.findViewById(R.id.tvDecryptedContent);
            tvNoteDate = itemView.findViewById(R.id.tvNoteDate);
            tvRawEncrypted = itemView.findViewById(R.id.tvRawEncrypted);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }

        public void bind(Note note, EncryptionManager encryptionManager, OnNoteClickListener listener) {
            tvNoteTitle.setText(note.getTitle());
            tvNoteDate.setText(note.getFormattedDate());

            try {
                String decrypted = encryptionManager.decrypt(note.getEncryptedContent(), note.getIv());
                tvDecryptedContent.setText(decrypted);
            } catch (Exception e) {
                tvDecryptedContent.setText("[Decryption Failed]");
            }

            String rawInfo = "Cipher: " + note.getEncryptedContent() + "\nIV: " + note.getIv();
            tvRawEncrypted.setText(rawInfo);

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onNoteClick(note);
                }
            });

            btnDelete.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onDeleteClick(note);
                }
            });
        }
    }
}
