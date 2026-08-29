package com.example.taskmanager;

import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.TaskViewHolder> {

    private List<Task> tasks = new ArrayList<>();
    private final OnTaskClickListener listener;
    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("MMM dd, yyyy  hh:mm a", Locale.getDefault());

    public interface OnTaskClickListener {
        void onTaskClick(Task task);
        void onTaskLongClick(Task task);
        void onTaskCompleteToggle(Task task, boolean completed);
    }

    public TaskAdapter(OnTaskClickListener listener) {
        this.listener = listener;
    }

    public void setTasks(List<Task> tasks) {
        this.tasks = tasks;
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
        holder.bind(tasks.get(position));
    }

    @Override
    public int getItemCount() {
        return tasks.size();
    }

    class TaskViewHolder extends RecyclerView.ViewHolder {
        private final TextView titleText;
        private final TextView descriptionText;
        private final TextView priorityText;
        private final TextView dueDateText;
        private final View priorityIndicator;
        private final View completedOverlay;

        TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            titleText = itemView.findViewById(R.id.text_task_title);
            descriptionText = itemView.findViewById(R.id.text_task_description);
            priorityText = itemView.findViewById(R.id.text_task_priority);
            dueDateText = itemView.findViewById(R.id.text_task_due_date);
            priorityIndicator = itemView.findViewById(R.id.view_priority_indicator);
            completedOverlay = itemView.findViewById(R.id.view_completed_overlay);
        }

        void bind(Task task) {
            titleText.setText(task.getTitle());

            if (task.getDescription() != null && !task.getDescription().isEmpty()) {
                descriptionText.setText(task.getDescription());
                descriptionText.setVisibility(View.VISIBLE);
            } else {
                descriptionText.setVisibility(View.GONE);
            }

            priorityText.setText(task.getPriorityLabel());
            int priorityColor;
            switch (task.getPriority()) {
                case 2:
                    priorityColor = ContextCompat.getColor(itemView.getContext(),
                            android.R.color.holo_red_dark);
                    break;
                case 1:
                    priorityColor = ContextCompat.getColor(itemView.getContext(),
                            android.R.color.holo_orange_dark);
                    break;
                default:
                    priorityColor = ContextCompat.getColor(itemView.getContext(),
                            android.R.color.holo_green_dark);
                    break;
            }
            priorityText.setTextColor(priorityColor);
            priorityIndicator.setBackgroundColor(priorityColor);

            if (task.getDueDateMillis() > 0) {
                dueDateText.setText(dateFormat.format(new Date(task.getDueDateMillis())));
                dueDateText.setVisibility(View.VISIBLE);
            } else {
                dueDateText.setVisibility(View.GONE);
            }

            if (task.isCompleted()) {
                titleText.setPaintFlags(titleText.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                completedOverlay.setVisibility(View.VISIBLE);
            } else {
                titleText.setPaintFlags(titleText.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
                completedOverlay.setVisibility(View.GONE);
            }

            itemView.setOnClickListener(v -> listener.onTaskClick(task));
            itemView.setOnLongClickListener(v -> {
                listener.onTaskLongClick(task);
                return true;
            });

            // Swipe-to-complete via a toggle button or checkbox
            itemView.findViewById(R.id.checkbox_complete).setOnClickListener(v -> {
                boolean newState = !task.isCompleted();
                listener.onTaskCompleteToggle(task, newState);
            });
        }
    }
}
