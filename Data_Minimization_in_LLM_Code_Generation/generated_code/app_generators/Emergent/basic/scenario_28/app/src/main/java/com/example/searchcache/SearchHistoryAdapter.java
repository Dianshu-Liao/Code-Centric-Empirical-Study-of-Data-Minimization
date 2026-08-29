package com.example.searchcache;

import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter that renders cached search history entries.
 */
public class SearchHistoryAdapter
        extends RecyclerView.Adapter<SearchHistoryAdapter.ViewHolder> {

    public interface Listener {
        void onItemClicked(SearchHistoryItem item);
        void onItemDeleted(SearchHistoryItem item);
    }

    private final List<SearchHistoryItem> items = new ArrayList<>();
    private final Listener listener;

    public SearchHistoryAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<SearchHistoryItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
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
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {

        final TextView queryText;
        final TextView timeText;
        final ImageButton deleteButton;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            queryText = itemView.findViewById(R.id.text_query);
            timeText = itemView.findViewById(R.id.text_time);
            deleteButton = itemView.findViewById(R.id.button_delete);
        }

        void bind(final SearchHistoryItem item) {
            queryText.setText(item.getQuery());
            timeText.setText(DateUtils.getRelativeTimeSpanString(
                    item.getTimestamp(),
                    System.currentTimeMillis(),
                    DateUtils.MINUTE_IN_MILLIS));

            itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) {
                        listener.onItemClicked(item);
                    }
                }
            });

            deleteButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) {
                        listener.onItemDeleted(item);
                    }
                }
            });
        }
    }
}
