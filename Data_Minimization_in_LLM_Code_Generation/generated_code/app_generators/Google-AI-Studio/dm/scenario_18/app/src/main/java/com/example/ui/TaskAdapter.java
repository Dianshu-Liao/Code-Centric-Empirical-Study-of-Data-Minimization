package com.example.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.model.Task;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.TaskViewHolder> {

    public interface OnTaskActionListener {
        void onTaskCompletedChanged(Task task, boolean isCompleted);
        void onTaskClick(Task task);
        void onTaskDelete(Task task);
    }

    private final List<Task> tasks = new ArrayList<>();
    private final OnTaskActionListener listener;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault());

    public TaskAdapter(OnTaskActionListener listener) {
        this.listener = listener;
    }

    public void setTasks(List<Task> newTasks) {
        tasks.clear();
        if (newTasks != null) {
            tasks.addAll(newTasks);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_task, parent, false);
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
        CheckBox cbCompleted;
        TextView tvTitle, tvDescription, tvPriority, tvDueDate;
        ImageButton btnDelete;

        TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            cbCompleted = itemView.findViewById(R.id.cb_completed);
            tvTitle = itemView.findViewById(R.id.tv_title);
            tvDescription = itemView.findViewById(R.id.tv_description);
            tvPriority = itemView.findViewById(R.id.tv_priority);
            tvDueDate = itemView.findViewById(R.id.tv_due_date);
            btnDelete = itemView.findViewById(R.id.btn_delete);
        }

        void bind(Task task) {
            tvTitle.setText(task.getTitle());
            tvDescription.setText(task.getDescription());

            if (task.isCompleted()) {
                tvTitle.setPaintFlags(tvTitle.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                cbCompleted.setChecked(true);
            } else {
                tvTitle.setPaintFlags(tvTitle.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
                cbCompleted.setChecked(false);
            }

            // Priority badge
            switch (task.getPriority()) {
                case 3:
                    tvPriority.setText(R.string.priority_high);
                    tvPriority.setBackgroundColor(Color.parseColor("#EF4444"));
                    break;
                case 2:
                    tvPriority.setText(R.string.priority_medium);
                    tvPriority.setBackgroundColor(Color.parseColor("#F59E0B"));
                    break;
                default:
                    tvPriority.setText(R.string.priority_low);
                    tvPriority.setBackgroundColor(Color.parseColor("#10B981"));
                    break;
            }

            if (task.getDueDate() > 0) {
                tvDueDate.setVisibility(View.VISIBLE);
                tvDueDate.setText("Due: " + dateFormat.format(new Date(task.getDueDate())));
            } else {
                tvDueDate.setVisibility(View.GONE);
            }

            cbCompleted.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (listener != null) {
                    listener.onTaskCompletedChanged(task, isChecked);
                }
            });

            itemView.setOnClickListener(v -> {
                if (listener != null) listener.onTaskClick(task);
            });

            btnDelete.setOnClickListener(v -> {
                if (listener != null) listener.onTaskDelete(task);
            });
        }
    }
}
