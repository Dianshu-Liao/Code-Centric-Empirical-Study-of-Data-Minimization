package com.example.localnotes;

import android.content.SharedPreferences;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.RecyclerView;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class NotesAdapter extends RecyclerView.Adapter<NotesAdapter.VH> {

    public interface Listener {
        void onNoteClick(@NonNull Note note);
        void onNoteLongClick(@NonNull Note note);
    }

    private final List<Note> items = new ArrayList<>();
    private final Listener listener;

    public NotesAdapter(@NonNull List<Note> initial, @NonNull Listener listener) {
        this.items.addAll(initial);
        this.listener = listener;
    }

    public void setItems(@NonNull List<Note> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.row_note, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Note n = items.get(position);

        String title = n.title;
        String body = n.body;

        if (TextUtils.isEmpty(title)) {
            title = body;
        }
        if (TextUtils.isEmpty(title)) {
            title = h.itemView.getContext().getString(R.string.untitled);
        }

        h.title.setText(title);

        String preview = body == null ? "" : body.trim();
        if (preview.length() > 120) preview = preview.substring(0, 120) + "…";
        h.preview.setText(preview);

        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(h.itemView.getContext());
        boolean showTs = sp.getBoolean(SettingsActivity.KEY_SHOW_TIMESTAMPS, true);
        if (showTs) {
            String ts = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                    .format(new Date(n.updatedAt));
            h.timestamp.setVisibility(View.VISIBLE);
            h.timestamp.setText(ts);
        } else {
            h.timestamp.setVisibility(View.GONE);
        }

        h.itemView.setOnClickListener(v -> listener.onNoteClick(n));
        h.itemView.setOnLongClickListener(v -> {
            listener.onNoteLongClick(n);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView preview;
        final TextView timestamp;

        VH(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.textTitle);
            preview = itemView.findViewById(R.id.textPreview);
            timestamp = itemView.findViewById(R.id.textTimestamp);
        }
    }
}
