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

/** RecyclerView adapter rendering decrypted task rows. */
public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.TaskViewHolder> {

    public interface Listener {
        void onToggleComplete(@NonNull Task task, boolean completed);
        void onOpen(@NonNull Task task);
    }

    private final List<Task> items = new ArrayList<>();
    private final Listener listener;

    public TaskAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<Task> tasks) {
        items.clear();
        items.addAll(tasks);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_task, parent, false);
        return new TaskViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        holder.bind(items.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class TaskViewHolder extends RecyclerView.ViewHolder {
        private final CheckBox checkBox;
        private final TextView titleView;
        private final TextView subtitleView;
        private final View priorityDot;

        TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            checkBox = itemView.findViewById(R.id.task_checkbox);
            titleView = itemView.findViewById(R.id.task_title);
            subtitleView = itemView.findViewById(R.id.task_subtitle);
            priorityDot = itemView.findViewById(R.id.task_priority_dot);
        }

        void bind(Task task, Listener listener) {
            titleView.setText(task.title);
            subtitleView.setText(buildSubtitle(task));

            int color;
            switch (task.priority) {
                case 2: color = 0xFFD32F2F; break; // high
                case 1: color = 0xFFF9A825; break; // medium
                default: color = 0xFF388E3C;        // low
            }
            priorityDot.setBackgroundColor(color);

            checkBox.setOnCheckedChangeListener(null);
            checkBox.setChecked(task.completed);
            checkBox.setOnCheckedChangeListener((b, checked) ->
                    listener.onToggleComplete(task, checked));

            itemView.setOnClickListener(v -> listener.onOpen(task));
        }

        private String buildSubtitle(Task task) {
            StringBuilder sb = new StringBuilder();
            if (task.dueAt > 0) {
                sb.append(itemView.getContext().getString(R.string.due_prefix))
                        .append(' ')
                        .append(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                                .format(new Date(task.dueAt)));
            }
            if (task.hasReminder()) {
                if (sb.length() > 0) sb.append("  •  ");
                sb.append(itemView.getContext().getString(R.string.reminder_set));
            }
            return sb.toString();
        }
    }
}
