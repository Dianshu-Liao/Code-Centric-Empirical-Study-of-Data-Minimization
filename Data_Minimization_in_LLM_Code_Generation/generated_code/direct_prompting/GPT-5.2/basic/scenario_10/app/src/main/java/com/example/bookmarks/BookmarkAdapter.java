package com.example.bookmarks;

import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.bookmarks.data.Bookmark;

import java.util.ArrayList;
import java.util.List;

public class BookmarkAdapter extends RecyclerView.Adapter<BookmarkAdapter.VH> {

    public interface Listener {
        void onDelete(Bookmark bookmark);
    }

    private final List<Bookmark> items = new ArrayList<>();
    private final Listener listener;

    public BookmarkAdapter(List<Bookmark> initial, Listener listener) {
        if (initial != null) items.addAll(initial);
        this.listener = listener;
    }

    public void setItems(List<Bookmark> newItems) {
        items.clear();
        if (newItems != null) items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_bookmark, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Bookmark b = items.get(position);
        holder.tvTitle.setText(b.title);
        holder.tvUrl.setText(b.url);

        holder.itemView.setOnClickListener(v -> {
            try {
                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(b.url));
                v.getContext().startActivity(i);
            } catch (Exception ignored) { }
        });

        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) listener.onDelete(b);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvTitle;
        TextView tvUrl;
        ImageButton btnDelete;

        VH(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvUrl = itemView.findViewById(R.id.tvUrl);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }
}
