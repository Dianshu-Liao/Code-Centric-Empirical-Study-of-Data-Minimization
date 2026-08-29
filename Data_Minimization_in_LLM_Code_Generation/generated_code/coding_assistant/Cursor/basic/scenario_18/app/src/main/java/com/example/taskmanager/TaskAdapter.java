package com.example.taskmanager;

import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.text.DateFormat;
import java.util.List;

public class TaskAdapter extends ArrayAdapter<Task> {

    public interface Listener {
        void onCompleteClicked(Task task);
        void onDeleteClicked(Task task);
    }

    private final DateFormat dateFormat = DateFormat.getDateTimeInstance();
    private final Listener listener;

    public TaskAdapter(@NonNull Context context, @NonNull List<Task> tasks, @NonNull Listener listener) {
        super(context, 0, tasks);
        this.listener = listener;
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        View view = convertView;
        if (view == null) {
            view = LayoutInflater.from(getContext()).inflate(R.layout.item_task, parent, false);
        }

        Task task = getItem(position);
        if (task == null) {
            return view;
        }

        TextView title = view.findViewById(R.id.textTitle);
        TextView notes = view.findViewById(R.id.textNotes);
        TextView due = view.findViewById(R.id.textDue);
        Button complete = view.findViewById(R.id.buttonComplete);
        Button delete = view.findViewById(R.id.buttonDelete);

        String decoratedTitle = task.isCompleted() ? "[Done] " + task.getTitle() : task.getTitle();
        title.setText(decoratedTitle);
        notes.setVisibility(TextUtils.isEmpty(task.getNotes()) ? View.GONE : View.VISIBLE);
        notes.setText(task.getNotes());
        due.setText(getContext().getString(R.string.due_label, dateFormat.format(task.getDueAtMillis())));

        complete.setEnabled(!task.isCompleted());
        complete.setOnClickListener(v -> listener.onCompleteClicked(task));
        delete.setOnClickListener(v -> listener.onDeleteClicked(task));

        return view;
    }
}
