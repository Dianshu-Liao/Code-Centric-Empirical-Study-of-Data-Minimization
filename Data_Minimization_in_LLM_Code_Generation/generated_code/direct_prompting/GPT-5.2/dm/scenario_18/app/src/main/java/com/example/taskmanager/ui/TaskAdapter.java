package com.example.taskmanager.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.taskmanager.R;
import com.example.taskmanager.data.Task;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.VH> {

    public interface Listener {
        void onToggleCompleted(@NonNull Task task, boolean completed);
        void onDelete(@NonNull Task task);
        void onEdit(@NonNull Task task);
    }

    private final Listener listener;
    private final List<Task> items = new ArrayList<>();
    private final DateFormat dateFormat = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);

    public TaskAdapter(@NonNull Listener listener) {
        this.listener = listener;
        setHasStableIds(true);
    }

    public void submit(@NonNull List<Task> tasks) {
        items.clear();
        items.addAll(tasks);
        notifyDataSetChanged();
    }

    @Override
    public long getItemId(int position) {
        return items.get(position).id;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.row_task, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Task t = items.get(position);

        h.cbCompleted.setOnCheckedChangeListener(null);
        h.cbCompleted.setChecked(t.completed);
        h.tvTitle.setText(t.title);

        if (t.notes != null && !t.notes.trim().isEmpty()) {
            h.tvNotes.setVisibility(View.VISIBLE);
            h.tvNotes.setText(t.notes);
        } else {
            h.tvNotes.setVisibility(View.GONE);
        }

        h.tvMeta.setText(dateFormat.format(new Date(t.createdAt)));

        if (t.reminderAt > 0) {
            h.tvReminder.setVisibility(View.VISIBLE);
            h.tvReminder.setText(h.itemView.getContext().getString(
                    R.string.reminder_at, dateFormat.format(new Date(t.reminderAt))
            ));
        } else {
            h.tvReminder.setVisibility(View.GONE);
        }

        h.cbCompleted.setOnCheckedChangeListener((buttonView, isChecked) -> listener.onToggleCompleted(t, isChecked));
        h.btnDelete.setOnClickListener(v -> listener.onDelete(t));
        h.btnEdit.setOnClickListener(v -> listener.onEdit(t));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        CheckBox cbCompleted;
        TextView tvTitle;
        TextView tvNotes;
        TextView tvMeta;
        TextView tvReminder;
        ImageButton btnDelete;
        ImageButton btnEdit;

        VH(@NonNull View itemView) {
            super(itemView);
            cbCompleted = itemView.findViewById(R.id.cbCompleted);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvNotes = itemView.findViewById(R.id.tvNotes);
            tvMeta = itemView.findViewById(R.id.tvMeta);
            tvReminder = itemView.findViewById(R.id.tvReminder);
            btnDelete = itemView.findViewById(R.id.btnDelete);
            btnEdit = itemView.findViewById(R.id.btnEdit);
        }
    }
}
