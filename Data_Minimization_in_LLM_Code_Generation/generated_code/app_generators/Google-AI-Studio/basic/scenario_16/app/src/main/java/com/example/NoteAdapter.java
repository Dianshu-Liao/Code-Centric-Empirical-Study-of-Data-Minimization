package com.example;

import android.graphics.Color;
import android.text.format.DateFormat;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Date;

public class NoteAdapter extends ListAdapter<Note, NoteAdapter.NoteViewHolder> {

    public interface OnNoteClickListener {
        void onNoteClick(Note note);
        void onPinClick(Note note);
    }

    private final OnNoteClickListener listener;
    private String fontSizeSetting = "medium";

    public NoteAdapter(OnNoteClickListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    public void setFontSizeSetting(String fontSize) {
        this.fontSizeSetting = fontSize;
        notifyDataSetChanged();
    }

    private static final DiffUtil.ItemCallback<Note> DIFF_CALLBACK = new DiffUtil.ItemCallback<Note>() {
        @Override
        public boolean areItemsTheSame(@NonNull Note oldItem, @NonNull Note newItem) {
            return oldItem.getId() == newItem.getId();
        }

        @Override
        public boolean areContentsTheSame(@NonNull Note oldItem, @NonNull Note newItem) {
            return oldItem.getTitle().equals(newItem.getTitle()) &&
                    oldItem.getContent().equals(newItem.getContent()) &&
                    oldItem.getCategory().equals(newItem.getCategory()) &&
                    oldItem.isPinned() == newItem.isPinned() &&
                    oldItem.getColorHex() == newItem.getColorHex() &&
                    oldItem.getTimestamp() == newItem.getTimestamp();
        }
    };

    @NonNull
    @Override
    public NoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_note, parent, false);
        return new NoteViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NoteViewHolder holder, int position) {
        Note note = getItem(position);
        holder.bind(note);
    }

    class NoteViewHolder extends RecyclerView.ViewHolder {
        private final CardView cardView;
        private final TextView tvTitle;
        private final TextView tvContent;
        private final TextView tvCategory;
        private final TextView tvDate;
        private final ImageButton btnPin;
        private final View colorIndicator;

        public NoteViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.cardViewNote);
            tvTitle = itemView.findViewById(R.id.tvNoteTitle);
            tvContent = itemView.findViewById(R.id.tvNoteContent);
            tvCategory = itemView.findViewById(R.id.tvNoteCategory);
            tvDate = itemView.findViewById(R.id.tvNoteDate);
            btnPin = itemView.findViewById(R.id.btnPin);
            colorIndicator = itemView.findViewById(R.id.viewColorIndicator);

            itemView.setOnClickListener(v -> {
                int pos = getAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && listener != null) {
                    listener.onNoteClick(getItem(pos));
                }
            });

            btnPin.setOnClickListener(v -> {
                int pos = getAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && listener != null) {
                    listener.onPinClick(getItem(pos));
                }
            });
        }

        public void bind(Note note) {
            tvTitle.setText(note.getTitle().isEmpty() ? "(No Title)" : note.getTitle());
            tvContent.setText(note.getContent());
            tvCategory.setText(note.getCategory());

            CharSequence dateStr = DateFormat.format("MMM dd, yyyy  hh:mm a", new Date(note.getTimestamp()));
            tvDate.setText(dateStr);

            btnPin.setImageResource(note.isPinned() ? android.R.drawable.btn_star_big_on : android.R.drawable.btn_star_big_off);

            if (note.getColorHex() != 0) {
                colorIndicator.setBackgroundColor(note.getColorHex());
            } else {
                colorIndicator.setBackgroundColor(Color.TRANSPARENT);
            }

            float titleSize = 18f;
            float contentSize = 14f;
            if ("small".equals(fontSizeSetting)) {
                titleSize = 15f;
                contentSize = 12f;
            } else if ("large".equals(fontSizeSetting)) {
                titleSize = 22f;
                contentSize = 17f;
            }
            tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, titleSize);
            tvContent.setTextSize(TypedValue.COMPLEX_UNIT_SP, contentSize);
        }
    }
}
