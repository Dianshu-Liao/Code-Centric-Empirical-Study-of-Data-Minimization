package com.example.taskmanager;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.taskmanager.adapter.TaskAdapter;
import com.example.taskmanager.db.TaskDao;
import com.example.taskmanager.model.Task;
import com.example.taskmanager.prefs.PreferenceManager;
import com.example.taskmanager.reminder.ReminderScheduler;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;

/**
 * Main screen: displays the task list, hosts the add-task FAB and menu actions.
 */
public class MainActivity extends AppCompatActivity
        implements TaskAdapter.OnTaskInteractionListener {

    private TaskDao taskDao;
    private PreferenceManager prefs;
    private TaskAdapter adapter;
    private TextView emptyView;

    private final ActivityResultLauncher<Intent> editLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> reloadTasks());

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    granted -> { /* No-op: reminders simply won't post if denied. */ });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        taskDao = new TaskDao(this);
        prefs = new PreferenceManager(this);

        emptyView = findViewById(R.id.empty_view);

        RecyclerView recyclerView = findViewById(R.id.task_list);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TaskAdapter(new ArrayList<>(), this);
        recyclerView.setAdapter(adapter);

        FloatingActionButton fab = findViewById(R.id.fab_add_task);
        fab.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddEditTaskActivity.class);
            editLauncher.launch(intent);
        });

        maybeRequestNotificationPermission();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateGreeting();
        reloadTasks();
    }

    private void updateGreeting() {
        TextView greeting = findViewById(R.id.greeting_text);
        String name = prefs.getUsername();
        if (name == null || name.trim().isEmpty()) {
            greeting.setText(getString(R.string.greeting_default));
        } else {
            greeting.setText(getString(R.string.greeting_named, name));
        }
    }

    private void reloadTasks() {
        List<Task> tasks = taskDao.getAll(prefs.getSortOrder());
        adapter.setTasks(tasks);
        emptyView.setVisibility(tasks.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void maybeRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_settings) {
            editLauncher.launch(new Intent(this, SettingsActivity.class));
            return true;
        } else if (id == R.id.action_sort) {
            showSortDialog();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showSortDialog() {
        final String[] keys = {
                TaskDao.SORT_BY_CREATED,
                TaskDao.SORT_BY_DUE_DATE,
                TaskDao.SORT_BY_PRIORITY
        };
        final String[] labels = {
                getString(R.string.sort_created),
                getString(R.string.sort_due),
                getString(R.string.sort_priority)
        };

        int checked = 0;
        String current = prefs.getSortOrder();
        for (int i = 0; i < keys.length; i++) {
            if (keys[i].equals(current)) {
                checked = i;
                break;
            }
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.sort_title)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    prefs.setSortOrder(keys[which]);
                    dialog.dismiss();
                    reloadTasks();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    // region TaskAdapter callbacks

    @Override
    public void onTaskClick(Task task) {
        Intent intent = new Intent(this, AddEditTaskActivity.class);
        intent.putExtra(AddEditTaskActivity.EXTRA_TASK_ID, task.getId());
        editLauncher.launch(intent);
    }

    @Override
    public void onTaskToggle(Task task, boolean completed) {
        task.setCompleted(completed);
        taskDao.setCompleted(task.getId(), completed);
        if (completed) {
            // Completing a task cancels its pending reminder.
            ReminderScheduler.cancel(this, task.getId());
        } else if (task.hasReminder()) {
            ReminderScheduler.schedule(this, task);
        }
        reloadTasks();
    }

    @Override
    public void onTaskLongClick(Task task) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_title)
                .setMessage(getString(R.string.delete_message, task.getTitle()))
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    taskDao.delete(task.getId());
                    ReminderScheduler.cancel(this, task.getId());
                    reloadTasks();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    // endregion
}
