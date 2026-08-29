package com.example.bookmarks.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.bookmarks.R;
import com.example.bookmarks.model.Bookmark;

import java.util.ArrayList;
import java.util.List;

public final class BookmarkAdapter extends RecyclerView.Adapter<BookmarkAdapter.VH> {

    private final List<Bookmark> items = new ArrayList<>();

    public void submit(List<Bookmark> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_bookmark, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Bookmark b = items.get(position);
        holder.title.setText(b.title);
        holder.url.setText(b.url);
        if (b.note == null || b.note.isEmpty()) {
            holder.note.setVisibility(View.GONE);
        } else {
            holder.note.setVisibility(View.VISIBLE);
            holder.note.setText(b.note);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class VH extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView url;
        final TextView note;

        VH(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.item_title);
            url = itemView.findViewById(R.id.item_url);
            note = itemView.findViewById(R.id.item_note);
        }
    }
}
