package com.example.taskmanager.ui;

import android.os.Bundle;
import android.widget.Switch;

import androidx.appcompat.app.AppCompatActivity;

import com.example.taskmanager.R;
import com.example.taskmanager.data.TaskRepository;
import com.example.taskmanager.prefs.Prefs;
import com.example.taskmanager.reminders.ReminderScheduler;

public class SettingsActivity extends AppCompatActivity {

    private Switch switchIncludeCompleted;
    private Switch switchNotifications;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        switchIncludeCompleted = findViewById(R.id.switchIncludeCompleted);
        switchNotifications = findViewById(R.id.switchNotifications);

        switchIncludeCompleted.setChecked(Prefs.includeCompleted(this));
        switchNotifications.setChecked(Prefs.notificationsEnabled(this));

        switchIncludeCompleted.setOnCheckedChangeListener((buttonView, isChecked) ->
                Prefs.setIncludeCompleted(this, isChecked));

        switchNotifications.setOnCheckedChangeListener((buttonView, isChecked) -> {
            Prefs.setNotificationsEnabled(this, isChecked);
            if (!isChecked) {
                // Cancel all scheduled reminders by rescheduling none: easiest is to cancel per task.
                TaskRepository repo = new TaskRepository(this);
                for (var t : repo.listWithFutureReminders()) {
                    ReminderScheduler.cancel(this, t.id);
                }
            } else {
                TaskRepository repo = new TaskRepository(this);
                ReminderScheduler.rescheduleAll(this, repo.listWithFutureReminders());
            }
        });

        findViewById(R.id.btnClose).setOnClickListener(v -> finish());
    }
}
