package com.example.draftmessages.ui;

import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.draftmessages.R;
import com.example.draftmessages.data.Draft;

/**
 * RecyclerView adapter that renders the list of saved drafts.
 */
public class DraftAdapter extends ListAdapter<Draft, DraftAdapter.DraftViewHolder> {

    public interface OnDraftClickListener {
        void onDraftClick(Draft draft);
    }

    private final OnDraftClickListener listener;

    public DraftAdapter(OnDraftClickListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    private static final DiffUtil.ItemCallback<Draft> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<Draft>() {
                @Override
                public boolean areItemsTheSame(@NonNull Draft oldItem, @NonNull Draft newItem) {
                    return oldItem.getId() == newItem.getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull Draft oldItem, @NonNull Draft newItem) {
                    return oldItem.getTitle().equals(newItem.getTitle())
                            && oldItem.getBody().equals(newItem.getBody())
                            && oldItem.getUpdatedAt() == newItem.getUpdatedAt();
                }
            };

    @NonNull
    @Override
    public DraftViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_draft, parent, false);
        return new DraftViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DraftViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    class DraftViewHolder extends RecyclerView.ViewHolder {
        private final TextView titleView;
        private final TextView bodyView;
        private final TextView timeView;

        DraftViewHolder(@NonNull View itemView) {
            super(itemView);
            titleView = itemView.findViewById(R.id.text_title);
            bodyView = itemView.findViewById(R.id.text_body);
            timeView = itemView.findViewById(R.id.text_time);

            itemView.setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && listener != null) {
                    listener.onDraftClick(getItem(pos));
                }
            });
        }

        void bind(Draft draft) {
            String title = draft.getTitle().trim();
            titleView.setText(title.isEmpty()
                    ? itemView.getContext().getString(R.string.untitled_draft)
                    : title);
            bodyView.setText(draft.getBody().trim());
            CharSequence relative = DateUtils.getRelativeTimeSpanString(
                    draft.getUpdatedAt(),
                    System.currentTimeMillis(),
                    DateUtils.MINUTE_IN_MILLIS);
            timeView.setText(relative);
        }
    }
}
