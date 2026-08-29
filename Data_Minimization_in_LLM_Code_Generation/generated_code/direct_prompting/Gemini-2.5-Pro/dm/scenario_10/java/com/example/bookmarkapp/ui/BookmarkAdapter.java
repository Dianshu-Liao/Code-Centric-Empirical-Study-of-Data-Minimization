package com.example.bookmarkapp.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.bookmarkapp.R;
import com.example.bookmarkapp.model.Bookmark;

import java.util.List;

public class BookmarkAdapter extends RecyclerView.Adapter<BookmarkAdapter.BookmarkViewHolder> {

    private final List<Bookmark> bookmarks;
    private final OnDeleteClickListener deleteClickListener;

    public interface OnDeleteClickListener {
        void onDelete(Bookmark bookmark);
    }

    public BookmarkAdapter(List<Bookmark> bookmarks, OnDeleteClickListener deleteClickListener) {
        this.bookmarks = bookmarks;
        this.deleteClickListener = deleteClickListener;
    }

    @NonNull
    @Override
    public BookmarkViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_bookmark, parent, false);
        return new BookmarkViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BookmarkViewHolder holder, int position) {
        Bookmark bookmark = bookmarks.get(position);
        holder.bind(bookmark, deleteClickListener);
    }

    @Override
    public int getItemCount() {
        return bookmarks.size();
    }

    public void setBookmarks(List<Bookmark> newBookmarks) {
        bookmarks.clear();
        bookmarks.addAll(newBookmarks);
        notifyDataSetChanged();
    }

    public void addBookmark(Bookmark bookmark) {
        bookmarks.add(0, bookmark); // Add to the top of the list
        notifyItemInserted(0);
    }

    public void removeBookmark(Bookmark bookmark) {
        int position = bookmarks.indexOf(bookmark);
        if (position > -1) {
            bookmarks.remove(position);
            notifyItemRemoved(position);
        }
    }

    static class BookmarkViewHolder extends RecyclerView.ViewHolder {
        private final TextView urlTextView;
        private final ImageButton deleteButton;

        public BookmarkViewHolder(@NonNull View itemView) {
            super(itemView);
            urlTextView = itemView.findViewById(R.id.bookmarkUrlTextView);
            deleteButton = itemView.findViewById(R.id.deleteButton);
        }

        public void bind(final Bookmark bookmark, final OnDeleteClickListener listener) {
            urlTextView.setText(bookmark.getUrl());
            deleteButton.setOnClickListener(v -> listener.onDelete(bookmark));
        }
    }
}
