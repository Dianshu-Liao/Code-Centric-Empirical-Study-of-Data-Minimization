package com.example.searchcache.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.searchcache.R;
import com.example.searchcache.data.SearchHistoryEntry;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter for the cached search history list. Holds only decrypted
 * terms in memory for the currently visible window.
 */
public final class SearchHistoryAdapter
        extends RecyclerView.Adapter<SearchHistoryAdapter.ViewHolder> {

    public interface Listener {
        void onItemClicked(SearchHistoryEntry entry);

        void onItemDeleted(SearchHistoryEntry entry);
    }

    private final List<SearchHistoryEntry> items = new ArrayList<>();
    private final Listener listener;

    public SearchHistoryAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<SearchHistoryEntry> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_search_history, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        SearchHistoryEntry entry = items.get(position);
        holder.term.setText(entry.term);
        holder.itemView.setOnClickListener(v -> listener.onItemClicked(entry));
        holder.delete.setOnClickListener(v -> listener.onItemDeleted(entry));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class ViewHolder extends RecyclerView.ViewHolder {
        final TextView term;
        final ImageButton delete;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            term = itemView.findViewById(R.id.itemTerm);
            delete = itemView.findViewById(R.id.itemDelete);
        }
    }
}
