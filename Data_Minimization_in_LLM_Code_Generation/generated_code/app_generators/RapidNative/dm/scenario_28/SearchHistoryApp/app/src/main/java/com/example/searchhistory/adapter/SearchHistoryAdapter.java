package com.example.searchhistory.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.searchhistory.R;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter for displaying search history items.
 *
 * Data minimization: only holds the query string — no timestamps,
 * identifiers, or metadata are exposed to the UI layer.
 */
public class SearchHistoryAdapter
        extends RecyclerView.Adapter<SearchHistoryAdapter.ViewHolder> {

    private final List<String> mSearchQueries = new ArrayList<>();
    private OnItemClickListener mOnItemClickListener;
    private OnDeleteClickListener mOnDeleteClickListener;

    public interface OnItemClickListener {
        void onItemClick(@NonNull String query);
    }

    public interface OnDeleteClickListener {
        void onDeleteClick(@NonNull String query, int position);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        mOnItemClickListener = listener;
    }

    public void setOnDeleteClickListener(OnDeleteClickListener listener) {
        mOnDeleteClickListener = listener;
    }

    /**
     * Replace the entire dataset. The adapter only holds query strings.
     */
    public void setData(@NonNull List<String> queries) {
        mSearchQueries.clear();
        mSearchQueries.addAll(queries);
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
        String query = mSearchQueries.get(position);
        holder.bind(query, position);
    }

    @Override
    public int getItemCount() {
        return mSearchQueries.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final TextView queryText;
        private final ImageButton deleteButton;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            queryText = itemView.findViewById(R.id.text_query);
            deleteButton = itemView.findViewById(R.id.button_delete);

            itemView.setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && mOnItemClickListener != null) {
                    mOnItemClickListener.onItemClick(mSearchQueries.get(pos));
                }
            });

            deleteButton.setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && mOnDeleteClickListener != null) {
                    mOnDeleteClickListener.onDeleteClick(mSearchQueries.get(pos), pos);
                }
            });
        }

        void bind(@NonNull String query, int position) {
            queryText.setText(query);
        }
    }
}
