package com.example.searchhistorycache;

import android.database.Cursor;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.searchhistorycache.db.SearchHistoryContract;

public class SearchHistoryAdapter extends RecyclerView.Adapter<SearchHistoryAdapter.HistoryViewHolder> {

    private Cursor cursor;
    private final OnHistoryItemClickListener listener;

    public interface OnHistoryItemClickListener {
        void onHistoryItemClick(String query);
    }

    public SearchHistoryAdapter(Cursor cursor, OnHistoryItemClickListener listener) {
        this.cursor = cursor;
        this.listener = listener;
    }

    @NonNull
    @Override
    public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.history_item, parent, false);
        return new HistoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HistoryViewHolder holder, int position) {
        if (cursor != null && cursor.moveToPosition(position)) {
            int queryColumnIndex = cursor.getColumnIndex(SearchHistoryContract.HistoryEntry.COLUMN_NAME_QUERY);
            if (queryColumnIndex != -1) {
                String query = cursor.getString(queryColumnIndex);
                holder.bind(query, listener);
            }
        }
    }

    @Override
    public int getItemCount() {
        return (cursor != null) ? cursor.getCount() : 0;
    }

    public void swapCursor(Cursor newCursor) {
        if (cursor != null) {
            cursor.close();
        }
        cursor = newCursor;
        notifyDataSetChanged();
    }

    static class HistoryViewHolder extends RecyclerView.ViewHolder {
        private final TextView queryTextView;

        HistoryViewHolder(@NonNull View itemView) {
            super(itemView);
            queryTextView = itemView.findViewById(R.id.history_query_text);
        }

        void bind(final String query, final OnHistoryItemClickListener listener) {
            queryTextView.setText(query);
            itemView.setOnClickListener(v -> listener.onHistoryItemClick(query));
        }
    }
}
