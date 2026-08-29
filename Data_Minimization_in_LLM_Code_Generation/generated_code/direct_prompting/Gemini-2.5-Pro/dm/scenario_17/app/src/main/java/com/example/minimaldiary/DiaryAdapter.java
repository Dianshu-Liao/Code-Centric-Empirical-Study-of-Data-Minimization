package com.example.minimaldiary;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.minimaldiary.database.DiaryEntry;
import com.example.minimaldiary.databinding.ItemEntryBinding;

import java.text.SimpleDateFormat;
import java.util.Locale;

public class DiaryAdapter extends ListAdapter<DiaryEntry, DiaryAdapter.EntryViewHolder> {

    private final OnItemClickListener listener;

    public DiaryAdapter(OnItemClickListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    private static final DiffUtil.ItemCallback<DiaryEntry> DIFF_CALLBACK = new DiffUtil.ItemCallback<DiaryEntry>() {
        @Override
        public boolean areItemsTheSame(@NonNull DiaryEntry oldItem, @NonNull DiaryEntry newItem) {
            return oldItem.id == newItem.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull DiaryEntry oldItem, @NonNull DiaryEntry newItem) {
            return oldItem.content.equals(newItem.content) &&
                    oldItem.date.equals(newItem.date) &&
                    (oldItem.mood == null ? newItem.mood == null : oldItem.mood.equals(newItem.mood));
        }
    };

    @NonNull
    @Override
    public EntryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemEntryBinding binding = ItemEntryBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new EntryViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull EntryViewHolder holder, int position) {
        DiaryEntry currentEntry = getItem(position);
        holder.bind(currentEntry, listener);
    }

    static class EntryViewHolder extends RecyclerView.ViewHolder {
        private final ItemEntryBinding binding;
        private final SimpleDateFormat dateFormat = new SimpleDateFormat("MMMM d, yyyy", Locale.getDefault());

        public EntryViewHolder(ItemEntryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(final DiaryEntry entry, final OnItemClickListener listener) {
            binding.textViewDate.setText(dateFormat.format(entry.date));
            binding.textViewContentPreview.setText(entry.content);

            if (entry.mood != null && !entry.mood.isEmpty()) {
                binding.textViewMood.setText(entry.mood);
                binding.textViewMood.setVisibility(View.VISIBLE);
            } else {
                binding.textViewMood.setVisibility(View.GONE);
            }

            itemView.setOnClickListener(v -> listener.onItemClick(entry));
        }
    }

    public interface OnItemClickListener {
        void onItemClick(DiaryEntry entry);
    }
}
