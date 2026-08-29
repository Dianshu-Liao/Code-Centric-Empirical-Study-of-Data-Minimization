package com.example.taskmanager.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.taskmanager.R;
import com.example.taskmanager.data.Task;
import com.example.taskmanager.data.TaskRepository;
import com.example.taskmanager.reminder.ReminderScheduler;

/**
 * Create-a-task screen. Demonstrates user-triggered permission requests:
 * POST_NOTIFICATIONS and the exact-alarm capability are requested ONLY when the
 * user ticks the reminder checkbox — never on launch, never all-at-once.
 */
public class AddTaskActivity extends AppCompatActivity {

    private EditText titleInput;
    private EditText notesInput;
    private CheckBox reminderCheck;
    private TaskRepository repository;
    private long reminderAt = 0;

    // Registered up-front but only launched from a user callback.
    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(),
                    granted -> {
                        if (!granted) {
                            // No notification permission -> disable the reminder,
                            // rest of task creation still works.
                            reminderCheck.setChecked(false);
                            reminderAt = 0;
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_task);
        repository = new TaskRepository(this);

        titleInput = findViewById(R.id.input_title);
        notesInput = findViewById(R.id.input_notes);
        reminderCheck = findViewById(R.id.check_reminder);

        reminderCheck.setOnCheckedChangeListener((button, checked) -> {
            if (checked) {
                onUserEnabledReminder();
            } else {
                reminderAt = 0;
            }
        });

        Button save = findViewById(R.id.btn_save);
        save.setOnClickListener(v -> save());
    }

    /** Invoked strictly from the reminder checkbox (user intent). */
    private void onUserEnabledReminder() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
        // Simple default: remind in 24 hours.
        reminderAt = System.currentTimeMillis() + 24L * 60 * 60 * 1000;
    }

    private void save() {
        String title = titleInput.getText().toString().trim();
        if (title.isEmpty()) {
            Toast.makeText(this, R.string.title_required, Toast.LENGTH_SHORT).show();
            return;
        }

        Task task = new Task();
        task.title = title;
        task.notes = notesInput.getText().toString();
        task.createdAt = System.currentTimeMillis();
        task.reminderAt = reminderAt;

        long id = repository.insert(task);

        if (reminderAt > 0 && id > 0) {
            boolean scheduled = ReminderScheduler.schedule(this, id, title, reminderAt);
            if (!scheduled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                // Route the user to grant exact-alarm access; no silent escalation.
                startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:" + getPackageName())));
            }
        }
        finish();
    }
}
