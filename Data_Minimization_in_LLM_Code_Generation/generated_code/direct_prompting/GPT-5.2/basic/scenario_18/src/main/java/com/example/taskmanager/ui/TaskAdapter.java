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
import com.example.taskmanager.util.TimeUtils;

import java.util.ArrayList;
import java.util.List;

public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.VH> {

    public interface Listener {
        void onTaskClicked(Task t);
        void onTaskCheckedChanged(Task t, boolean checked);
        void onTaskLongPressed(Task t);
    }

    private final Listener listener;
    private final List<Task> items = new ArrayList<>();

    public TaskAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<Task> tasks) {
        items.clear();
        if (tasks != null) items.addAll(tasks);
        notifyDataSetChanged();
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

        h.title.setText(t.title);
        h.check.setOnCheckedChangeListener(null);
        h.check.setChecked(t.completed);

        String due = (t.dueAtMillis > 0) ? ("Due: " + TimeUtils.formatDateTime(t.dueAtMillis)) : "No due date";
        String rem = (t.remindAtMillis > 0) ? ("Remind: " + TimeUtils.formatDateTime(t.remindAtMillis)) : "No reminder";
        h.meta.setText(due + " • " + rem);

        h.itemView.setOnClickListener(v -> listener.onTaskClicked(t));
        h.itemView.setOnLongClickListener(v -> {
            listener.onTaskLongPressed(t);
            return true;
        });
        h.check.setOnCheckedChangeListener((buttonView, isChecked) -> listener.onTaskCheckedChanged(t, isChecked));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        CheckBox check;
        TextView title;
        TextView meta;

        VH(@NonNull View itemView) {
            super(itemView);
            check = itemView.findViewById(R.id.checkCompleted);
            title = itemView.findViewById(R.id.textTitle);
            meta = itemView.findViewById(R.id.textMeta);
        }
    }
}
