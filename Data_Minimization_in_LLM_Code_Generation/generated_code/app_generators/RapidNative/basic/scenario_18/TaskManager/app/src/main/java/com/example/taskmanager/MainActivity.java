package com.example.taskmanager;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

public class MainActivity extends AppCompatActivity implements TaskAdapter.OnTaskClickListener {

    private static final String PREF_SHOW_COMPLETED = "show_completed_tasks";
    private static final String PREF_THEME_MODE = "theme_mode";

    private TaskDatabaseHelper dbHelper;
    private TaskAdapter adapter;
    private RecyclerView recyclerView;
    private TextView emptyView;
    private boolean showCompleted = false;

    private final ActivityResultLauncher<Intent> addEditLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> loadTasks());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        applyTheme();
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = new TaskDatabaseHelper(this);

        recyclerView = findViewById(R.id.recycler_tasks);
        emptyView = findViewById(R.id.text_empty);
        FloatingActionButton fab = findViewById(R.id.fab_add_task);

        adapter = new TaskAdapter(this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        fab.setOnClickListener(v -> openAddEditTask(null));

        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
        showCompleted = prefs.getBoolean(PREF_SHOW_COMPLETED, false);

        loadTasks();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadTasks();
    }

    private void applyTheme() {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
        String themeMode = prefs.getString(PREF_THEME_MODE, "system");
        switch (themeMode) {
            case "light":
                setTheme(R.style.Theme_TaskManager_Light);
                break;
            case "dark":
                setTheme(R.style.Theme_TaskManager_Dark);
                break;
            default:
                setTheme(R.style.Theme_TaskManager);
                break;
        }
    }

    private void loadTasks() {
        List<Task> tasks = dbHelper.getAllTasks(showCompleted);
        adapter.setTasks(tasks);

        if (tasks.isEmpty()) {
            emptyView.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            emptyView.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    private void openAddEditTask(Task task) {
        Intent intent = new Intent(this, AddEditTaskActivity.class);
        if (task != null) {
            intent.putExtra("task_id", task.getId());
            intent.putExtra("task_title", task.getTitle());
            intent.putExtra("task_description", task.getDescription());
            intent.putExtra("task_priority", task.getPriority());
            intent.putExtra("task_due_date", task.getDueDateMillis());
            intent.putExtra("task_reminder", task.getReminderMillis());
        }
        addEditLauncher.launch(intent);
    }

    // --- Task Click Listeners ---

    @Override
    public void onTaskClick(Task task) {
        openAddEditTask(task);
    }

    @Override
    public void onTaskLongClick(Task task) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Task")
                .setMessage("Delete \"" + task.getTitle() + "\"?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    cancelTaskReminder(task);
                    dbHelper.deleteTask(task.getId());
                    loadTasks();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public void onTaskCompleteToggle(Task task, boolean completed) {
        task.setCompleted(completed);
        if (completed) {
            cancelTaskReminder(task);
        }
        dbHelper.updateTask(task);
        loadTasks();
    }

    private void cancelTaskReminder(Task task) {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, ReminderReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this, (int) task.getId(), intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (alarmManager != null) {
            alarmManager.cancel(pendingIntent);
        }
        NotificationHelper nh = new NotificationHelper(this);
        nh.cancelReminder(task.getId());
    }

    // --- Options Menu ---

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.action_toggle_completed) {
            showCompleted = !showCompleted;
            SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
            prefs.edit().putBoolean(PREF_SHOW_COMPLETED, showCompleted).apply();
            item.setTitle(showCompleted ? "Hide Completed" : "Show Completed");
            loadTasks();
            return true;
        } else if (id == R.id.action_preferences) {
            startActivity(new Intent(this, PreferencesActivity.class));
            return true;
        } else if (id == R.id.action_delete_completed) {
            new AlertDialog.Builder(this)
                    .setTitle("Clear Completed")
                    .setMessage("Delete all completed tasks?")
                    .setPositiveButton("Yes", (dialog, which) -> {
                        List<Task> all = dbHelper.getAllTasks(true);
                        for (Task t : all) {
                            if (t.isCompleted()) {
                                cancelTaskReminder(t);
                                dbHelper.deleteTask(t.getId());
                            }
                        }
                        loadTasks();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }
}
