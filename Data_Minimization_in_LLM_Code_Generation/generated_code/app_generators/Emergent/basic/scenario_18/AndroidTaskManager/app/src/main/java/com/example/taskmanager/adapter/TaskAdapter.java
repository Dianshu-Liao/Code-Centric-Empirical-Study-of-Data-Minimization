package com.example.taskmanager.adapter;

import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.taskmanager.R;
import com.example.taskmanager.model.Task;

import java.text.DateFormat;
import java.util.Date;
import java.util.List;

/**
 * RecyclerView adapter that renders a list of tasks.
 */
public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.TaskViewHolder> {

    public interface OnTaskInteractionListener {
        void onTaskClick(Task task);

        void onTaskToggle(Task task, boolean completed);

        void onTaskLongClick(Task task);
    }

    private final List<Task> tasks;
    private final OnTaskInteractionListener listener;

    public TaskAdapter(List<Task> tasks, OnTaskInteractionListener listener) {
        this.tasks = tasks;
        this.listener = listener;
    }

    public void setTasks(List<Task> newTasks) {
        this.tasks.clear();
        this.tasks.addAll(newTasks);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_task, parent, false);
        return new TaskViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        Task task = tasks.get(position);
        holder.bind(task);
    }

    @Override
    public int getItemCount() {
        return tasks.size();
    }

    class TaskViewHolder extends RecyclerView.ViewHolder {

        final CheckBox checkBox;
        final TextView titleView;
        final TextView descriptionView;
        final TextView metaView;
        final View priorityIndicator;

        TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            checkBox = itemView.findViewById(R.id.task_checkbox);
            titleView = itemView.findViewById(R.id.task_title);
            descriptionView = itemView.findViewById(R.id.task_description);
            metaView = itemView.findViewById(R.id.task_meta);
            priorityIndicator = itemView.findViewById(R.id.task_priority_indicator);
        }

        void bind(Task task) {
            titleView.setText(task.getTitle());

            if (task.getDescription() == null || task.getDescription().trim().isEmpty()) {
                descriptionView.setVisibility(View.GONE);
            } else {
                descriptionView.setVisibility(View.VISIBLE);
                descriptionView.setText(task.getDescription());
            }

            // Strike-through completed tasks.
            if (task.isCompleted()) {
                titleView.setPaintFlags(titleView.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            } else {
                titleView.setPaintFlags(titleView.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
            }

            // Avoid firing the listener while recycling.
            checkBox.setOnCheckedChangeListener(null);
            checkBox.setChecked(task.isCompleted());
            checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (listener != null) {
                    listener.onTaskToggle(task, isChecked);
                }
            });

            // Priority indicator colour.
            int colorRes;
            switch (task.getPriority()) {
                case Task.PRIORITY_HIGH:
                    colorRes = R.color.priority_high;
                    break;
                case Task.PRIORITY_LOW:
                    colorRes = R.color.priority_low;
                    break;
                case Task.PRIORITY_MEDIUM:
                default:
                    colorRes = R.color.priority_medium;
                    break;
            }
            priorityIndicator.setBackgroundColor(
                    ContextCompat.getColor(itemView.getContext(), colorRes));

            // Meta line: due date and reminder indicators.
            StringBuilder meta = new StringBuilder();
            DateFormat df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
            if (task.hasDueDate()) {
                meta.append(itemView.getContext().getString(R.string.due_prefix))
                        .append(" ")
                        .append(df.format(new Date(task.getDueDate())));
            }
            if (task.hasReminder()) {
                if (meta.length() > 0) {
                    meta.append("  •  ");
                }
                meta.append(itemView.getContext().getString(R.string.reminder_prefix))
                        .append(" ")
                        .append(df.format(new Date(task.getReminderTime())));
            }
            if (meta.length() == 0) {
                metaView.setVisibility(View.GONE);
            } else {
                metaView.setVisibility(View.VISIBLE);
                metaView.setText(meta.toString());
            }

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onTaskClick(task);
                }
            });

            itemView.setOnLongClickListener(v -> {
                if (listener != null) {
                    listener.onTaskLongClick(task);
                }
                return true;
            });
        }
    }
}
