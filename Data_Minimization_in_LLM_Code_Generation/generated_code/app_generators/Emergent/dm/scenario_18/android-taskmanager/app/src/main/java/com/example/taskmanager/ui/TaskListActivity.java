package com.example.taskmanager.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.taskmanager.R;
import com.example.taskmanager.data.Task;
import com.example.taskmanager.data.TaskRepository;
import com.example.taskmanager.reminder.ReminderScheduler;
import com.example.taskmanager.security.Session;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

/** Main task list. Gated on an unlocked session. */
public class TaskListActivity extends AppCompatActivity {

    private static final int PAGE_SIZE = 100;

    private TaskRepository repository;
    private TaskAdapter adapter;
    private View emptyView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_task_list);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        repository = new TaskRepository(this);
        emptyView = findViewById(R.id.empty_view);

        RecyclerView recycler = findViewById(R.id.task_recycler);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TaskAdapter(new TaskAdapter.Listener() {
            @Override
            public void onToggleComplete(@NonNull Task task, boolean completed) {
                repository.setCompleted(task.id, completed);
                if (completed) {
                    ReminderScheduler.cancel(TaskListActivity.this, task.id);
                }
                reload();
            }

            @Override
            public void onOpen(@NonNull Task task) {
                Intent i = new Intent(TaskListActivity.this, TaskEditActivity.class);
                i.putExtra(TaskEditActivity.EXTRA_TASK_ID, task.id);
                startActivity(i);
            }
        });
        recycler.setAdapter(adapter);

        FloatingActionButton fab = findViewById(R.id.fab_add);
        fab.setOnClickListener(v ->
                startActivity(new Intent(this, TaskEditActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!Session.isUnlocked()) {
            // Session was locked/reset elsewhere; return to the lock screen.
            startActivity(new Intent(this, UnlockActivity.class));
            finish();
            return;
        }
        reload();
    }

    private void reload() {
        List<Task> tasks = repository.getTasks(true, PAGE_SIZE, 0);
        adapter.submit(tasks);
        emptyView.setVisibility(tasks.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_task_list, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
