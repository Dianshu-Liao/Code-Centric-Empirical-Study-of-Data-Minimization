package com.taskmanager.app;

import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * RecyclerView adapter for task list display.
 * Uses ListAdapter with DiffUtil for efficient incremental updates.
 */
public final class TaskAdapter extends ListAdapter<Task, TaskAdapter.TaskViewHolder> {

    private final OnTaskActionListener listener;
    private final SimpleDateFormat dateFormat;
    private final SimpleDateFormat timeFormat;

    public interface OnTaskActionListener {
        void onTaskClicked(long taskId);
        void onTaskCompleted(long taskId, boolean completed);
        void onTaskDeleted(long taskId);
    }

    public TaskAdapter(OnTaskActionListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
        this.dateFormat = new SimpleDateFormat("EEE, MMM d", Locale.getDefault());
        this.timeFormat = new SimpleDateFormat("h:mm a", Locale.getDefault());
    }

    private static final DiffUtil.ItemCallback<Task> DIFF_CALLBACK = new DiffUtil.ItemCallback<Task>() {
        @Override
        public boolean areItemsTheSame(@NonNull Task oldItem, @NonNull Task newItem) {
            return oldItem.getId() == newItem.getId();
        }

        @Override
        public boolean areContentsTheSame(@NonNull Task oldItem, @NonNull Task newItem) {
            return oldItem.getTitle().equals(newItem.getTitle())
                    && oldItem.getDueDateMillis() == newItem.getDueDateMillis()
                    && oldItem.getPriority() == newItem.getPriority()
                    && oldItem.getStatus() == newItem.getStatus()
                    && oldItem.getReminderOffsetMillis() == newItem.getReminderOffsetMillis();
        }
    };

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_task, parent, false);
        return new TaskViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    final class TaskViewHolder extends RecyclerView.ViewHolder {

        private final CheckBox checkCompleted;
        private final TextView textTitle;
        private final TextView textDueDate;
        private final TextView textPriority;
        private final View priorityIndicator;
        private final View btnDelete;

        TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            checkCompleted = itemView.findViewById(R.id.check_completed);
            textTitle = itemView.findViewById(R.id.text_title);
            textDueDate = itemView.findViewById(R.id.text_due_date);
            textPriority = itemView.findViewById(R.id.text_priority);
            priorityIndicator = itemView.findViewById(R.id.priority_indicator);
            btnDelete = itemView.findViewById(R.id.btn_delete);
        }

        void bind(Task task) {
            // Title
            textTitle.setText(task.getTitle());
            if (task.isCompleted()) {
                textTitle.setAlpha(0.5f);
                textTitle.setPaintFlags(textTitle.getPaintFlags()
                        | android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);
            } else {
                textTitle.setAlpha(1.0f);
                textTitle.setPaintFlags(textTitle.getPaintFlags()
                        & ~android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);
            }

            // Due date
            if (task.getDueDateMillis() > 0) {
                Date dueDate = new Date(task.getDueDateMillis());
                String dateStr = dateFormat.format(dueDate) + " at " + timeFormat.format(dueDate);
                textDueDate.setText(dateStr);
                textDueDate.setVisibility(View.VISIBLE);
            } else {
                textDueDate.setVisibility(View.GONE);
            }

            // Priority
            int priorityColor;
            String priorityLabel;
            switch (task.getPriority()) {
                case Task.PRIORITY_HIGH:
                    priorityColor = itemView.getContext().getColor(R.color.priority_high);
                    priorityLabel = itemView.getContext().getString(R.string.priority_high);
                    break;
                case Task.PRIORITY_LOW:
                    priorityColor = itemView.getContext().getColor(R.color.priority_low);
                    priorityLabel = itemView.getContext().getString(R.string.priority_low);
                    break;
                default:
                    priorityColor = itemView.getContext().getColor(R.color.priority_medium);
                    priorityLabel = itemView.getContext().getString(R.string.priority_medium);
                    break;
            }
            textPriority.setText(priorityLabel);
            textPriority.setTextColor(priorityColor);
            priorityIndicator.setBackgroundColor(priorityColor);

            // Completed checkbox
            checkCompleted.setOnCheckedChangeListener(null);
            checkCompleted.setChecked(task.isCompleted());
            checkCompleted.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (listener != null) {
                    listener.onTaskCompleted(task.getId(), isChecked);
                }
            });

            // Click to edit
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onTaskClicked(task.getId());
                }
            });

            // Delete button
            btnDelete.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onTaskDeleted(task.getId());
                }
            });
        }
    }
}
