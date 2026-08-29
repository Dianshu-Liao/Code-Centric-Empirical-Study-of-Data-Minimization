package com.example.taskmanager.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.taskmanager.R;
import com.example.taskmanager.data.Task;
import com.example.taskmanager.data.TaskRepository;
import com.example.taskmanager.prefs.Prefs;
import com.example.taskmanager.reminders.ReminderScheduler;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

public class MainActivity extends AppCompatActivity implements TaskAdapter.Listener {

    private TaskRepository repo;
    private TaskAdapter adapter;

    private final ActivityResultLauncher<Intent> addEditLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> refresh());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repo = new TaskRepository(this);

        RecyclerView rv = findViewById(R.id.recycler);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TaskAdapter(this);
        rv.setAdapter(adapter);

        FloatingActionButton fab = findViewById(R.id.fabAdd);
        fab.setOnClickListener(v -> addEditLauncher.launch(new Intent(this, AddEditTaskActivity.class)));

        findViewById(R.id.btnSettings).setOnClickListener(v ->
                addEditLauncher.launch(new Intent(this, SettingsActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        boolean includeCompleted = Prefs.includeCompleted(this);
        List<Task> tasks = repo.listAll(includeCompleted);
        adapter.submit(tasks);
    }

    @Override
    public void onTaskClicked(Task t) {
        Intent i = new Intent(this, AddEditTaskActivity.class);
        i.putExtra(AddEditTaskActivity.EXTRA_TASK_ID, t.id);
        addEditLauncher.launch(i);
    }

    @Override
    public void onTaskCheckedChanged(Task t, boolean checked) {
        t.completed = checked;
        if (checked) {
            t.remindAtMillis = 0;
            repo.update(t);
            ReminderScheduler.cancel(this, t.id);
        } else {
            repo.update(t);
            ReminderScheduler.schedule(this, t);
        }
        refresh();
    }

    @Override
    public void onTaskLongPressed(Task t) {
        new AlertDialog.Builder(this)
                .setTitle("Delete task?")
                .setMessage(t.title)
                .setPositiveButton("Delete", (d, w) -> {
                    repo.delete(t.id);
                    ReminderScheduler.cancel(this, t.id);
                    refresh();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
