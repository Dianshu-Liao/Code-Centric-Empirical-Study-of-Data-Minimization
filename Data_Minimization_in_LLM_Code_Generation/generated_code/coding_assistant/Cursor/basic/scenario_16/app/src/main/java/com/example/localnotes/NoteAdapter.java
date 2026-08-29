package com.example.localnotes;

import android.content.Context;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class NoteAdapter extends RecyclerView.Adapter<NoteAdapter.NoteViewHolder> {
    public interface Listener {
        void onClick(Note note);

        void onLongClick(Note note);
    }

    private final List<Note> items = new ArrayList<>();
    private final Listener listener;
    private int textSizeSp = 16;

    public NoteAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<Note> notes) {
        items.clear();
        items.addAll(notes);
        notifyDataSetChanged();
    }

    public void setTextSizeSp(int textSizeSp) {
        this.textSizeSp = textSizeSp;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public NoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        Context context = parent.getContext();
        int padding = dp(context, 10);

        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setGravity(Gravity.CENTER_VERTICAL);
        container.setPadding(padding, padding, padding, padding);
        container.setLayoutParams(new RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        TextView title = new TextView(context);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setMaxLines(1);

        TextView contentPreview = new TextView(context);
        contentPreview.setEllipsize(TextUtils.TruncateAt.END);
        contentPreview.setMaxLines(2);

        TextView updatedAt = new TextView(context);
        updatedAt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);

        container.addView(title);
        container.addView(contentPreview);
        container.addView(updatedAt);
        return new NoteViewHolder(container, title, contentPreview, updatedAt);
    }

    @Override
    public void onBindViewHolder(@NonNull NoteViewHolder holder, int position) {
        Note note = items.get(position);
        holder.title.setText(note.getTitle());
        holder.contentPreview.setText(note.getContent());
        holder.updatedAt.setText("Updated: " + DateFormat.getDateTimeInstance().format(new Date(note.getUpdatedAt())));
        holder.title.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSizeSp);
        holder.contentPreview.setTextSize(TypedValue.COMPLEX_UNIT_SP, Math.max(12, textSizeSp - 2));

        holder.itemView.setOnClickListener(v -> listener.onClick(note));
        holder.itemView.setOnLongClickListener(v -> {
            listener.onLongClick(note);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private int dp(Context context, int value) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value,
                context.getResources().getDisplayMetrics()
        );
    }

    static class NoteViewHolder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView contentPreview;
        final TextView updatedAt;

        NoteViewHolder(@NonNull View itemView, TextView title, TextView contentPreview, TextView updatedAt) {
            super(itemView);
            this.title = title;
            this.contentPreview = contentPreview;
            this.updatedAt = updatedAt;
        }
    }
}
