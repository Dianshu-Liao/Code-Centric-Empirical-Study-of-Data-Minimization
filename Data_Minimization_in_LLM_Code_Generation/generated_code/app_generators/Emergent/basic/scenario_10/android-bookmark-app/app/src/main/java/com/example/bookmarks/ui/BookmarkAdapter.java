package com.example.bookmarks.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.bookmarks.R;
import com.example.bookmarks.model.Bookmark;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter that renders the list of bookmarks.
 */
public class BookmarkAdapter extends RecyclerView.Adapter<BookmarkAdapter.BookmarkViewHolder> {

    public interface OnBookmarkActionListener {
        void onDelete(Bookmark bookmark);

        void onOpen(Bookmark bookmark);
    }

    private final List<Bookmark> bookmarks = new ArrayList<>();
    private final OnBookmarkActionListener listener;

    public BookmarkAdapter(OnBookmarkActionListener listener) {
        this.listener = listener;
    }

    public void setBookmarks(List<Bookmark> newBookmarks) {
        bookmarks.clear();
        if (newBookmarks != null) {
            bookmarks.addAll(newBookmarks);
        }
        notifyDataSetChanged();
    }

    public void addBookmark(Bookmark bookmark) {
        bookmarks.add(0, bookmark);
        notifyItemInserted(0);
    }

    public void removeBookmark(Bookmark bookmark) {
        int index = bookmarks.indexOf(bookmark);
        if (index >= 0) {
            bookmarks.remove(index);
            notifyItemRemoved(index);
        }
    }

    public int getItemCountSafe() {
        return bookmarks.size();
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
        holder.bind(bookmarks.get(position));
    }

    @Override
    public int getItemCount() {
        return bookmarks.size();
    }

    class BookmarkViewHolder extends RecyclerView.ViewHolder {

        private final TextView titleView;
        private final TextView urlView;
        private final ImageButton deleteButton;

        BookmarkViewHolder(@NonNull View itemView) {
            super(itemView);
            titleView = itemView.findViewById(R.id.text_title);
            urlView = itemView.findViewById(R.id.text_url);
            deleteButton = itemView.findViewById(R.id.button_delete);
        }

        void bind(final Bookmark bookmark) {
            titleView.setText(bookmark.getTitle());
            urlView.setText(bookmark.getUrl());

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onOpen(bookmark);
                }
            });

            deleteButton.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onDelete(bookmark);
                }
            });
        }
    }
}
