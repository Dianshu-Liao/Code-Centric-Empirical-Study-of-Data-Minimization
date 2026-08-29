package com.taskmanager.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

/**
 * Main activity — displays the task list.
 *
 * Permission behavior: No permissions are requested at launch.
 * POST_NOTIFICATIONS is requested only when the user adds a reminder
 * (triggered from TaskDetailActivity), tied to the user's Save action.
 */
public class MainActivity extends AppCompatActivity
        implements TaskAdapter.OnTaskActionListener {

    private RecyclerView recyclerTasks;
    private TextView textEmpty;
    private TextView textTaskCount;
    private FloatingActionButton fabAdd;
    private TaskAdapter adapter;
    private DatabaseHelper dbHelper;
    private SecurePreferences prefs;

    private final ActivityResultLauncher<Intent> addTaskLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == RESULT_OK) {
                            refreshTaskList();
                        }
                    });

    private final ActivityResultLauncher<Intent> editTaskLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == RESULT_OK) {
                            refreshTaskList();
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = DatabaseHelper.getInstance(this);
        prefs = SecurePreferences.getInstance(this);

        recyclerTasks = findViewById(R.id.recycler_tasks);
        textEmpty = findViewById(R.id.text_empty);
        textTaskCount = findViewById(R.id.text_task_count);
        fabAdd = findViewById(R.id.fab_add);

        setSupportActionBar(findViewById(R.id.toolbar));

        adapter = new TaskAdapter(this);
        recyclerTasks.setLayoutManager(new LinearLayoutManager(this));
        recyclerTasks.setAdapter(adapter);

        fabAdd.setOnClickListener(v -> {
            Intent intent = new Intent(this, TaskDetailActivity.class);
            intent.putExtra(TaskDetailActivity.EXTRA_MODE, TaskDetailActivity.MODE_CREATE);
            addTaskLauncher.launch(intent);
        });

        refreshTaskList();
    }

    private void refreshTaskList() {
        String sortCol = prefs.getSortColumn();
        boolean asc = prefs.getSortAscending();
        List<Task> tasks = dbHelper.getPendingTasks(sortCol, asc);

        if (tasks.isEmpty()) {
            textEmpty.setVisibility(View.VISIBLE);
            recyclerTasks.setVisibility(View.GONE);
            textTaskCount.setText("");
        } else {
            textEmpty.setVisibility(View.GONE);
            recyclerTasks.setVisibility(View.VISIBLE);
            textTaskCount.setText(tasks.size() + " tasks");
        }

        adapter.submitList(tasks);
    }

    @Override
    public void onTaskClicked(long taskId) {
        Intent intent = new Intent(this, TaskDetailActivity.class);
        intent.putExtra(TaskDetailActivity.EXTRA_MODE, TaskDetailActivity.MODE_EDIT);
        intent.putExtra(TaskDetailActivity.EXTRA_TASK_ID, taskId);
        editTaskLauncher.launch(intent);
    }

    @Override
    public void onTaskCompleted(long taskId, boolean completed) {
        if (completed) {
            dbHelper.completeTask(taskId);
            ReminderReceiver.cancelAlarm(this, taskId);
            NotificationHelper.cancelReminder(this, taskId);
        } else {
            Task task = dbHelper.getTaskById(taskId);
            if (task != null) {
                Task updated = task.toBuilder()
                        .status(Task.STATUS_PENDING)
                        .completedAtMillis(0)
                        .build();
                dbHelper.updateTask(updated);
                if (task.getReminderOffsetMillis() > 0 && task.getDueDateMillis() > 0) {
                    long triggerTime = task.getDueDateMillis() - task.getReminderOffsetMillis();
                    if (triggerTime > System.currentTimeMillis()) {
                        ReminderReceiver.scheduleAlarm(
                                this, taskId, task.getTitle(), triggerTime);
                    }
                }
            }
        }
        refreshTaskList();
    }

    @Override
    public void onTaskDeleted(long taskId) {
        dbHelper.deleteTask(taskId);
        ReminderReceiver.cancelAlarm(this, taskId);
        NotificationHelper.cancelReminder(this, taskId);
        refreshTaskList();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_preferences) {
            startActivity(new Intent(this, PreferencesActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshTaskList();
    }
}
