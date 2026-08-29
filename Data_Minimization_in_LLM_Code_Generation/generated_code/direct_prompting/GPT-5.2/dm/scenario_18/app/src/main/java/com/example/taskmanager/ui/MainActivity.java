package com.example.taskmanager.ui;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.taskmanager.BuildConfig;
import com.example.taskmanager.R;
import com.example.taskmanager.data.AppDatabase;
import com.example.taskmanager.data.Preferences;
import com.example.taskmanager.data.Task;
import com.example.taskmanager.data.TaskRepository;
import com.example.taskmanager.reminders.InAppReminderScheduler;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

public class MainActivity extends AppCompatActivity implements TaskAdapter.Listener {

    private TaskRepository repo;
    private InAppReminderScheduler reminderScheduler;
    private Preferences prefs;

    private RecyclerView recyclerView;
    private TaskAdapter adapter;

    private SwitchCompat switchShowCompleted;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_main);

        AppDatabase db = new AppDatabase(this);
        repo = new TaskRepository(db);
        reminderScheduler = new InAppReminderScheduler(this, repo);
        prefs = new Preferences(this);

        recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TaskAdapter(this);
        recyclerView.setAdapter(adapter);

        switchShowCompleted = findViewById(R.id.switchShowCompleted);
        switchShowCompleted.setChecked(prefs.getShowCompleted());
        switchShowCompleted.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.setShowCompleted(isChecked);
            loadTasks();
        });

        FloatingActionButton fabAdd = findViewById(R.id.fabAdd);
        fabAdd.setOnClickListener(v -> showAddTaskDialog());

        loadTasks();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // In-app reminders only: check due reminders when user returns to app.
        reminderScheduler.checkAndShowDueReminders();
    }

    private void loadTasks() {
        boolean showCompleted = prefs.getShowCompleted();
        List<Task> tasks = repo.listTasks(showCompleted);
        adapter.submit(tasks);
    }

    private void showAddTaskDialog() {
        View view = getLayoutInflater().inflate(R.layout.dialog_add_task, null);
        EditText etTitle = view.findViewById(R.id.etTitle);
        EditText etNotes = view.findViewById(R.id.etNotes);
        EditText etReminderMinutes = view.findViewById(R.id.etReminderMinutes);

        new AlertDialog.Builder(this)
                .setTitle(R.string.add_task)
                .setView(view)
                .setPositiveButton(R.string.save, (d, which) -> {
                    String title = etTitle.getText().toString().trim();
                    String notes = etNotes.getText().toString().trim();
                    String minutesStr = etReminderMinutes.getText().toString().trim();

                    if (TextUtils.isEmpty(title)) {
                        return;
                    }

                    // Data minimization: store only what is needed.
                    // Notes are optional; reminder is stored as an absolute timestamp if provided.
                    long reminderAt = 0L;
                    if (!TextUtils.isEmpty(minutesStr)) {
                        try {
                            int minutes = Integer.parseInt(minutesStr);
                            if (minutes > 0) {
                                reminderAt = System.currentTimeMillis() + minutes * 60_000L;
                            }
                        } catch (NumberFormatException ignored) {
                        }
                    }

                    Task t = new Task();
                    t.title = title;
                    t.notes = TextUtils.isEmpty(notes) ? null : notes;
                    t.createdAt = System.currentTimeMillis();
                    t.completed = false;
                    t.reminderAt = reminderAt;

                    repo.insertTask(t);
                    loadTasks();
                    reminderScheduler.checkAndShowDueReminders();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    public void onToggleCompleted(@NonNull Task task, boolean completed) {
        repo.setCompleted(task.id, completed);
        loadTasks();
    }

    @Override
    public void onDelete(@NonNull Task task) {
        repo.deleteTask(task.id);
        loadTasks();
    }

    @Override
    public void onEdit(@NonNull Task task) {
        View view = getLayoutInflater().inflate(R.layout.dialog_add_task, null);
        EditText etTitle = view.findViewById(R.id.etTitle);
        EditText etNotes = view.findViewById(R.id.etNotes);
        EditText etReminderMinutes = view.findViewById(R.id.etReminderMinutes);

        etTitle.setText(task.title);
        etNotes.setText(task.notes == null ? "" : task.notes);
        etReminderMinutes.setText("");

        new AlertDialog.Builder(this)
                .setTitle(R.string.edit_task)
                .setView(view)
                .setPositiveButton(R.string.save, (d, which) -> {
                    String title = etTitle.getText().toString().trim();
                    String notes = etNotes.getText().toString().trim();
                    String minutesStr = etReminderMinutes.getText().toString().trim();

                    if (TextUtils.isEmpty(title)) return;

                    long reminderAt = task.reminderAt;
                    if (!TextUtils.isEmpty(minutesStr)) {
                        try {
                            int minutes = Integer.parseInt(minutesStr);
                            if (minutes > 0) {
                                reminderAt = System.currentTimeMillis() + minutes * 60_000L;
                            } else {
                                reminderAt = 0L;
                            }
                        } catch (NumberFormatException ignored) {
                        }
                    }

                    repo.updateTask(task.id, title, TextUtils.isEmpty(notes) ? null : notes, reminderAt);
                    loadTasks();
                    reminderScheduler.checkAndShowDueReminders();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_cleanup) {
            // Data minimization: retention policy - delete completed tasks older than N days.
            int days = prefs.getRetentionDays();
            repo.deleteCompletedOlderThan(days);
            loadTasks();
            return true;
        } else if (item.getItemId() == R.id.action_retention) {
            showRetentionDialog();
            return true;
        } else if (item.getItemId() == R.id.action_about) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.app_name)
                    .setMessage(R.string.about_text)
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showRetentionDialog() {
        View view = getLayoutInflater().inflate(R.layout.dialog_retention, null);
        EditText etDays = view.findViewById(R.id.etRetentionDays);
        etDays.setText(String.valueOf(prefs.getRetentionDays()));

        new AlertDialog.Builder(this)
                .setTitle(R.string.retention_policy)
                .setView(view)
                .setPositiveButton(R.string.save, (d, which) -> {
                    String s = etDays.getText().toString().trim();
                    try {
                        int days = Integer.parseInt(s);
                        if (days < 0) days = 0;
                        prefs.setRetentionDays(days);
                    } catch (NumberFormatException e) {
                        if (BuildConfig.LOGGING_ENABLED) {
                            android.util.Log.d("TaskManager", "Invalid retention days");
                        }
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
