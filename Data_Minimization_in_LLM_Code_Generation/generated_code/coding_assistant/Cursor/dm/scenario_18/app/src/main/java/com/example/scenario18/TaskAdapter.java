package com.example.scenario18;

import android.content.Context;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class TaskAdapter extends BaseAdapter {
    private final LayoutInflater inflater;
    private final List<Task> tasks = new ArrayList<>();

    public TaskAdapter(Context context) {
        inflater = LayoutInflater.from(context);
    }

    public void submit(List<Task> newTasks) {
        tasks.clear();
        tasks.addAll(newTasks);
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return tasks.size();
    }

    @Override
    public Task getItem(int position) {
        return tasks.get(position);
    }

    @Override
    public long getItemId(int position) {
        return tasks.get(position).id;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View view = convertView;
        if (view == null) {
            view = inflater.inflate(android.R.layout.simple_list_item_2, parent, false);
        }
        Task task = getItem(position);
        TextView line1 = view.findViewById(android.R.id.text1);
        TextView line2 = view.findViewById(android.R.id.text2);

        String prefix = task.completed ? "[Done] " : "";
        line1.setText(prefix + task.title);

        String dueText = task.dueAtMillis > 0
                ? DateFormat.format("yyyy-MM-dd HH:mm", new Date(task.dueAtMillis)).toString()
                : "No due time";
        line2.setText("Due: " + dueText);
        return view;
    }
}
