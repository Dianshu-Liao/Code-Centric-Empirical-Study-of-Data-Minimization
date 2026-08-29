package com.example.diaryapp;

import android.content.Context;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DiaryAdapter extends RecyclerView.Adapter<DiaryAdapter.EntryViewHolder> {
    public interface OnDeleteClickListener {
        void onDeleteClick(DiaryEntry entry);
    }

    private final List<DiaryEntry> items = new ArrayList<>();
    private final OnDeleteClickListener deleteClickListener;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());

    public DiaryAdapter(OnDeleteClickListener deleteClickListener) {
        this.deleteClickListener = deleteClickListener;
    }

    public void submitList(List<DiaryEntry> entries) {
        items.clear();
        items.addAll(entries);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public EntryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        Context context = parent.getContext();

        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(context, 12), dp(context, 10), dp(context, 12), dp(context, 10));
        RecyclerView.LayoutParams params = new RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(dp(context, 8), dp(context, 6), dp(context, 8), dp(context, 6));
        container.setLayoutParams(params);

        TextView tvDate = new TextView(context);
        tvDate.setTypeface(Typeface.DEFAULT_BOLD);
        tvDate.setTextSize(14);
        container.addView(tvDate);

        TextView tvMood = new TextView(context);
        tvMood.setTextSize(13);
        container.addView(tvMood);

        TextView tvContent = new TextView(context);
        tvContent.setTextSize(16);
        tvContent.setPadding(0, dp(context, 6), 0, dp(context, 8));
        container.addView(tvContent);

        Button btnDelete = new Button(context);
        btnDelete.setText("Delete");
        container.addView(btnDelete);

        return new EntryViewHolder(container, tvDate, tvMood, tvContent, btnDelete);
    }

    @Override
    public void onBindViewHolder(@NonNull EntryViewHolder holder, int position) {
        DiaryEntry entry = items.get(position);
        holder.tvDate.setText(dateFormat.format(new Date(entry.getCreatedAt())));

        String moodText = entry.getMood();
        if (moodText == null || moodText.trim().isEmpty()) {
            holder.tvMood.setText("Mood: none");
        } else {
            holder.tvMood.setText("Mood: " + moodText);
        }

        holder.tvContent.setText(entry.getContent());
        holder.btnDelete.setOnClickListener(v -> deleteClickListener.onDeleteClick(entry));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    static class EntryViewHolder extends RecyclerView.ViewHolder {
        final TextView tvDate;
        final TextView tvMood;
        final TextView tvContent;
        final Button btnDelete;

        EntryViewHolder(
                @NonNull View itemView,
                TextView tvDate,
                TextView tvMood,
                TextView tvContent,
                Button btnDelete
        ) {
            super(itemView);
            this.tvDate = tvDate;
            this.tvMood = tvMood;
            this.tvContent = tvContent;
            this.btnDelete = btnDelete;
        }
    }
}
