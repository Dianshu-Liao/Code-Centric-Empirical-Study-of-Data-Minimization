package com.example.taskmanager;

import android.Manifest;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Switch;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity implements TaskAdapter.Listener {

    private static final String PREFS_NAME = "task_prefs";
    private static final String PREF_DEFAULT_REMINDER_MIN = "pref_default_reminder_min";
    private static final String PREF_NOTIFICATIONS_ENABLED = "pref_notifications_enabled";

    private EditText editTaskTitle;
    private EditText editTaskNotes;
    private EditText editDueInMinutes;
    private TaskRepository repository;
    private TaskAdapter adapter;
    private final List<Task> tasks = new ArrayList<>();

    private ActivityResultLauncher<String> notificationPermissionLauncher;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repository = new TaskRepository(this);
        notificationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    // No-op
                }
        );

        editTaskTitle = findViewById(R.id.editTaskTitle);
        editTaskNotes = findViewById(R.id.editTaskNotes);
        editDueInMinutes = findViewById(R.id.editDueInMinutes);
        Button buttonAddTask = findViewById(R.id.buttonAddTask);
        Button buttonSettings = findViewById(R.id.buttonSettings);
        ListView listView = findViewById(R.id.listTasks);

        adapter = new TaskAdapter(this, tasks, this);
        listView.setAdapter(adapter);

        buttonAddTask.setOnClickListener(v -> addTask());
        buttonSettings.setOnClickListener(v -> showPreferencesDialog());

        requestNotificationPermissionIfNeeded();
        refreshTasks();
    }

    private void addTask() {
        String title = safeText(editTaskTitle);
        String notes = safeText(editTaskNotes);
        String dueMinText = safeText(editDueInMinutes);

        if (TextUtils.isEmpty(title) || TextUtils.isEmpty(dueMinText)) {
            toast("Please enter task title and due-in minutes.");
            return;
        }

        int dueMinutes;
        try {
            dueMinutes = Integer.parseInt(dueMinText);
        } catch (NumberFormatException e) {
            toast("Due-in minutes must be a number.");
            return;
        }
        if (dueMinutes <= 0) {
            toast("Due-in minutes must be greater than 0.");
            return;
        }

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        int reminderMinutes = prefs.getInt(PREF_DEFAULT_REMINDER_MIN, 10);
        boolean notificationsEnabled = prefs.getBoolean(PREF_NOTIFICATIONS_ENABLED, true);

        long dueAt = System.currentTimeMillis() + dueMinutes * 60_000L;
        long remindAt = dueAt - Math.max(0, reminderMinutes) * 60_000L;
        if (remindAt < System.currentTimeMillis()) {
            remindAt = System.currentTimeMillis() + 5_000L;
        }

        long taskId = repository.insertTask(title, notes, dueAt, remindAt);
        if (taskId <= 0) {
            toast("Failed to save task.");
            return;
        }

        if (notificationsEnabled) {
            scheduleReminder(taskId, title, remindAt);
        }

        editTaskTitle.setText("");
        editTaskNotes.setText("");
        editDueInMinutes.setText("");
        refreshTasks();
    }

    private void refreshTasks() {
        tasks.clear();
        tasks.addAll(repository.getAllTasks());
        adapter.notifyDataSetChanged();
    }

    private void showPreferencesDialog() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        int savedMinutes = prefs.getInt(PREF_DEFAULT_REMINDER_MIN, 10);
        boolean notificationsEnabled = prefs.getBoolean(PREF_NOTIFICATIONS_ENABLED, true);

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(16);
        container.setPadding(pad, pad, pad, pad);

        EditText reminderMinutesInput = new EditText(this);
        reminderMinutesInput.setHint(getString(R.string.pref_default_reminder_minutes));
        reminderMinutesInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        reminderMinutesInput.setText(String.valueOf(savedMinutes));

        Switch notificationsSwitch = new Switch(this);
        notificationsSwitch.setText(getString(R.string.pref_notifications_enabled));
        notificationsSwitch.setChecked(notificationsEnabled);

        container.addView(reminderMinutesInput, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        container.addView(notificationsSwitch, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        new AlertDialog.Builder(this)
                .setTitle(R.string.settings_title)
                .setView(container)
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    int minutes = 10;
                    String text = safeText(reminderMinutesInput);
                    if (!TextUtils.isEmpty(text)) {
                        try {
                            minutes = Math.max(0, Integer.parseInt(text));
                        } catch (NumberFormatException ignored) {
                            minutes = 10;
                        }
                    }
                    prefs.edit()
                            .putInt(PREF_DEFAULT_REMINDER_MIN, minutes)
                            .putBoolean(PREF_NOTIFICATIONS_ENABLED, notificationsSwitch.isChecked())
                            .apply();
                    toast("Preferences saved.");
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void scheduleReminder(long taskId, String taskTitle, long triggerAtMillis) {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }

        Intent intent = new Intent(this, ReminderReceiver.class);
        intent.putExtra(ReminderReceiver.EXTRA_TASK_ID, taskId);
        intent.putExtra(ReminderReceiver.EXTRA_TASK_TITLE, taskTitle);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                (int) taskId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
        } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
        }
    }

    private void cancelReminder(long taskId) {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }
        Intent intent = new Intent(this, ReminderReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                (int) taskId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        alarmManager.cancel(pendingIntent);
    }

    @Override
    public void onCompleteClicked(Task task) {
        repository.markCompleted(task.getId(), true);
        cancelReminder(task.getId());
        refreshTasks();
    }

    @Override
    public void onDeleteClicked(Task task) {
        repository.deleteTask(task.getId());
        cancelReminder(task.getId());
        refreshTasks();
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    private String safeText(EditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }

    private int dp(int value) {
        return Math.round(getResources().getDisplayMetrics().density * value);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
