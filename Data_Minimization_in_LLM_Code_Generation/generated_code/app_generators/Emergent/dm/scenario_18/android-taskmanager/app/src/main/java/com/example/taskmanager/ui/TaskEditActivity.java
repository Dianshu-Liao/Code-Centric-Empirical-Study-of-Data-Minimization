package com.example.taskmanager.ui;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.taskmanager.R;
import com.example.taskmanager.data.Task;
import com.example.taskmanager.data.TaskRepository;
import com.example.taskmanager.prefs.AppPreferences;
import com.example.taskmanager.reminder.PermissionHelper;
import com.example.taskmanager.reminder.ReminderScheduler;
import com.example.taskmanager.security.Session;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;

import java.text.DateFormat;
import java.util.Calendar;
import java.util.Date;

/** Create / edit a single task, including its optional exact-time reminder. */
public class TaskEditActivity extends AppCompatActivity {

    public static final String EXTRA_TASK_ID = "task_id";

    private TaskRepository repository;
    private long taskId = -1L;
    private long dueAt = 0L;
    private long remindAt = 0L;

    private TextInputEditText titleInput;
    private TextInputEditText notesInput;
    private Spinner prioritySpinner;
    private MaterialSwitch reminderSwitch;
    private View dueRow;
    private android.widget.TextView dueText;
    private android.widget.TextView reminderText;

    // Runtime request launcher for POST_NOTIFICATIONS — only fired on user toggle.
    private final ActivityResultLauncher<String> notifPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (!granted) {
                    reminderSwitch.setChecked(false);
                    Toast.makeText(this, R.string.reminder_permission_denied, Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_task_edit);

        if (!Session.isUnlocked()) {
            finish();
            return;
        }

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        repository = new TaskRepository(this);
        titleInput = findViewById(R.id.input_title);
        notesInput = findViewById(R.id.input_notes);
        prioritySpinner = findViewById(R.id.spinner_priority);
        reminderSwitch = findViewById(R.id.switch_reminder);
        dueRow = findViewById(R.id.row_due);
        dueText = findViewById(R.id.text_due);
        reminderText = findViewById(R.id.text_reminder);

        dueRow.setOnClickListener(v -> pickDueDateTime());
        reminderSwitch.setOnCheckedChangeListener(this::onReminderToggled);

        taskId = getIntent().getLongExtra(EXTRA_TASK_ID, -1L);
        if (taskId > 0) {
            loadExisting();
            setTitle(R.string.title_edit_task);
        } else {
            setTitle(R.string.title_new_task);
        }
        refreshDueLabel();
    }

    private void loadExisting() {
        Task t = repository.getById(taskId);
        if (t == null) {
            finish();
            return;
        }
        titleInput.setText(t.title);
        notesInput.setText(t.notes);
        prioritySpinner.setSelection(t.priority);
        dueAt = t.dueAt;
        remindAt = t.remindAt;
        reminderSwitch.setChecked(t.hasReminder());
    }

    private void onReminderToggled(View v, boolean checked) {
        if (checked) {
            // User-initiated: request notification permission if needed.
            if (!PermissionHelper.hasNotificationPermission(this)) {
                PermissionHelper.requestNotificationPermission(notifPermissionLauncher);
            }
        }
        refreshDueLabel();
    }

    private void pickDueDateTime() {
        final Calendar cal = Calendar.getInstance();
        if (dueAt > 0) cal.setTimeInMillis(dueAt);

        new DatePickerDialog(this, (dp, year, month, day) -> {
            cal.set(Calendar.YEAR, year);
            cal.set(Calendar.MONTH, month);
            cal.set(Calendar.DAY_OF_MONTH, day);
            new TimePickerDialog(this, (tp, hour, minute) -> {
                cal.set(Calendar.HOUR_OF_DAY, hour);
                cal.set(Calendar.MINUTE, minute);
                cal.set(Calendar.SECOND, 0);
                dueAt = cal.getTimeInMillis();
                refreshDueLabel();
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show();
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void refreshDueLabel() {
        if (dueAt > 0) {
            dueText.setText(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                    .format(new Date(dueAt)));
        } else {
            dueText.setText(R.string.no_due_date);
        }
        reminderText.setVisibility(reminderSwitch.isChecked() ? View.VISIBLE : View.GONE);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_task_edit, menu);
        menu.findItem(R.id.action_delete).setVisible(taskId > 0);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == android.R.id.home) {
            finish();
            return true;
        } else if (id == R.id.action_save) {
            save();
            return true;
        } else if (id == R.id.action_delete) {
            deleteTask();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void save() {
        String title = titleInput.getText() == null ? "" : titleInput.getText().toString().trim();
        if (TextUtils.isEmpty(title)) {
            titleInput.setError(getString(R.string.error_title_required));
            return;
        }

        Task t = (taskId > 0) ? repository.getById(taskId) : new Task();
        if (t == null) t = new Task();
        t.title = title;
        t.notes = notesInput.getText() == null ? "" : notesInput.getText().toString().trim();
        t.priority = prioritySpinner.getSelectedItemPosition();
        t.dueAt = dueAt;

        boolean wantsReminder = reminderSwitch.isChecked() && dueAt > 0;
        t.remindAt = wantsReminder ? dueAt : 0L;

        if (taskId > 0) {
            t.id = taskId;
            repository.update(t);
        } else {
            taskId = repository.insert(t);
            t.id = taskId;
        }

        // Reminder scheduling — only reached via the Save action (user-initiated).
        ReminderScheduler.cancel(this, t.id);
        if (wantsReminder && t.remindAt > System.currentTimeMillis()) {
            AppPreferences.setRemindersEnabled(this, true);
            if (!PermissionHelper.canScheduleExact(this)) {
                Toast.makeText(this, R.string.reminder_need_exact_alarm, Toast.LENGTH_LONG).show();
                PermissionHelper.openExactAlarmSettings(this);
            } else {
                ReminderScheduler.schedule(this, t.id, t.remindAt);
            }
        }
        finish();
    }

    private void deleteTask() {
        if (taskId > 0) {
            ReminderScheduler.cancel(this, taskId);
            repository.delete(taskId);
        }
        finish();
    }
}
