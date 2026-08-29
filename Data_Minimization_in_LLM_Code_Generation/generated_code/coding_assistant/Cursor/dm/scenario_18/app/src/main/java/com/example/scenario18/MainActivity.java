package com.example.scenario18;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.util.List;

public class MainActivity extends AppCompatActivity {
    private TaskRepository repository;
    private PreferenceStore preferenceStore;
    private ReminderScheduler reminderScheduler;
    private TaskAdapter taskAdapter;

    private EditText titleInput;
    private EditText noteInput;
    private EditText dueMinutesInput;
    private EditText retentionDaysInput;
    private EditText defaultReminderMinutesInput;

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    preferenceStore.setRemindersEnabled(true);
                    Toast.makeText(this, "Reminders enabled", Toast.LENGTH_SHORT).show();
                } else {
                    preferenceStore.setRemindersEnabled(false);
                    Toast.makeText(this, "Notification permission denied", Toast.LENGTH_SHORT).show();
                }
                refreshTaskList();
            });

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repository = new TaskRepository(this);
        preferenceStore = new PreferenceStore(this);
        reminderScheduler = new ReminderScheduler(this);

        titleInput = findViewById(R.id.input_title);
        noteInput = findViewById(R.id.input_note);
        dueMinutesInput = findViewById(R.id.input_due_minutes);
        retentionDaysInput = findViewById(R.id.input_retention_days);
        defaultReminderMinutesInput = findViewById(R.id.input_default_reminder_minutes);
        Button addTaskButton = findViewById(R.id.button_add_task);
        Button savePrefsButton = findViewById(R.id.button_save_preferences);
        Button enableRemindersButton = findViewById(R.id.button_enable_reminders);
        Button purgeButton = findViewById(R.id.button_purge_expired);

        ListView listView = findViewById(R.id.list_tasks);
        taskAdapter = new TaskAdapter(this);
        listView.setAdapter(taskAdapter);

        listView.setOnItemClickListener((parent, view, position, id) -> {
            Task task = taskAdapter.getItem(position);
            boolean newState = !task.completed;
            repository.markCompleted(task.id, newState);
            if (newState) {
                reminderScheduler.cancelReminder(task.id);
            }
            refreshTaskList();
        });

        listView.setOnItemLongClickListener((parent, view, position, id) -> {
            Task task = taskAdapter.getItem(position);
            repository.deleteTask(task.id);
            reminderScheduler.cancelReminder(task.id);
            refreshTaskList();
            return true;
        });

        addTaskButton.setOnClickListener(v -> addTask());
        savePrefsButton.setOnClickListener(v -> savePreferences());
        enableRemindersButton.setOnClickListener(v -> requestNotificationPermissionIfNeeded());
        purgeButton.setOnClickListener(v -> purgeExpiredData());

        retentionDaysInput.setText(String.valueOf(preferenceStore.getRetentionDays()));
        defaultReminderMinutesInput.setText(String.valueOf(preferenceStore.getDefaultReminderMinutes()));

        purgeExpiredData();
        refreshTaskList();
    }

    private void addTask() {
        String title = trim(titleInput.getText().toString());
        if (TextUtils.isEmpty(title)) {
            Toast.makeText(this, "Title required", Toast.LENGTH_SHORT).show();
            return;
        }
        String note = trim(noteInput.getText().toString());
        int dueMinutes = parsePositiveInt(dueMinutesInput.getText().toString(), 0);
        long now = System.currentTimeMillis();
        long dueAtMillis = dueMinutes > 0 ? now + (dueMinutes * 60L * 1000L) : 0L;

        int reminderMinutes = preferenceStore.getDefaultReminderMinutes();
        long reminderAtMillis = dueAtMillis > 0 ? dueAtMillis - (reminderMinutes * 60L * 1000L) : 0L;
        if (reminderAtMillis <= now) {
            reminderAtMillis = 0L;
        }

        long taskId = repository.createTask(title, note, dueAtMillis, reminderAtMillis);
        if (taskId > 0 && preferenceStore.areRemindersEnabled() && reminderAtMillis > 0) {
            reminderScheduler.scheduleReminder(taskId, title, reminderAtMillis);
        }

        titleInput.setText("");
        noteInput.setText("");
        dueMinutesInput.setText("");
        refreshTaskList();
    }

    private void savePreferences() {
        int retentionDays = parsePositiveInt(retentionDaysInput.getText().toString(), preferenceStore.getRetentionDays());
        int reminderMinutes = parsePositiveInt(defaultReminderMinutesInput.getText().toString(), preferenceStore.getDefaultReminderMinutes());
        preferenceStore.setRetentionDays(retentionDays);
        preferenceStore.setDefaultReminderMinutes(reminderMinutes);
        purgeExpiredData();
        Toast.makeText(this, "Preferences saved", Toast.LENGTH_SHORT).show();
    }

    private void purgeExpiredData() {
        repository.purgeExpiredCompletedTasks(preferenceStore.getRetentionDays());
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            preferenceStore.setRemindersEnabled(true);
            Toast.makeText(this, "Reminders enabled", Toast.LENGTH_SHORT).show();
            return;
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED) {
            preferenceStore.setRemindersEnabled(true);
            Toast.makeText(this, "Reminders enabled", Toast.LENGTH_SHORT).show();
            return;
        }
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
    }

    private void refreshTaskList() {
        List<Task> tasks = repository.listRecentTasks(100);
        taskAdapter.submit(tasks);
    }

    private int parsePositiveInt(String text, int fallback) {
        try {
            int value = Integer.parseInt(text.trim());
            return Math.max(0, value);
        } catch (Exception ignored) {
            return fallback;
        }
    }

    private String trim(String text) {
        return text == null ? "" : text.trim();
    }
}
