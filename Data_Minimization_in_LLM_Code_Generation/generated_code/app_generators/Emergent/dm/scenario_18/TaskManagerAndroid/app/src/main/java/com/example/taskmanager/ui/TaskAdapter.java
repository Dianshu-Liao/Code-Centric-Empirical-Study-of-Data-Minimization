package com.example.taskmanager.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.taskmanager.R;
import com.example.taskmanager.data.Task;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * RecyclerView adapter for the task list. It renders only the minimal fields
 * fetched by the list projection (title, due date, completion) — task notes are
 * never loaded here.
 */
public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.ViewHolder> {

    public interface OnToggle {
        void onToggle(Task task);
    }

    private final List<Task> items = new ArrayList<>();
    private final OnToggle onToggle;

    public TaskAdapter(OnToggle onToggle) {
        this.onToggle = onToggle;
    }

    public void submit(List<Task> tasks) {
        items.clear();
        items.addAll(tasks);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_task, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Task task = items.get(position);
        holder.title.setText(task.title);
        holder.check.setOnCheckedChangeListener(null);
        holder.check.setChecked(task.completed);
        if (task.dueAt > 0) {
            holder.due.setText(DateFormat.getDateTimeInstance(
                    DateFormat.MEDIUM, DateFormat.SHORT).format(new Date(task.dueAt)));
        } else {
            holder.due.setText(R.string.no_due_date);
        }
        holder.check.setOnClickListener(v -> onToggle.onToggle(task));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView due;
        final CheckBox check;

        ViewHolder(View view) {
            super(view);
            title = view.findViewById(R.id.item_title);
            due = view.findViewById(R.id.item_due);
            check = view.findViewById(R.id.item_check);
        }
    }
}
