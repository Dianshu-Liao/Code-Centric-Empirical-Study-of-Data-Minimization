package com.example.bookmarks.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.bookmarks.R;
import com.example.bookmarks.data.Bookmark;

import java.util.ArrayList;
import java.util.List;

public class BookmarkAdapter extends RecyclerView.Adapter<BookmarkAdapter.BookmarkViewHolder> {
    private final List<Bookmark> items = new ArrayList<>();

    public void replaceItems(List<Bookmark> next) {
        items.clear();
        items.addAll(next);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public BookmarkViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_bookmark, parent, false);
        return new BookmarkViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BookmarkViewHolder holder, int position) {
        Bookmark item = items.get(position);
        holder.title.setText(item.getTitle());
        holder.url.setText(item.getUrl());
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class BookmarkViewHolder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView url;

        BookmarkViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.textTitle);
            url = itemView.findViewById(R.id.textUrl);
        }
    }
}
