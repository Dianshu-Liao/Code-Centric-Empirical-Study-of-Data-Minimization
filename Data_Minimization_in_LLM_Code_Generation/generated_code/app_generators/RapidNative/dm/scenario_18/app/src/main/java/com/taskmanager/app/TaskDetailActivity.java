package com.taskmanager.app;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Activity for creating and editing tasks.
 *
 * Reminder permission flow: POST_NOTIFICATIONS is requested only when the user
 * selects a non-zero reminder option and taps Save — the permission request is
 * explicitly tied to a user-initiated save action, not launched on activity start.
 */
public class TaskDetailActivity extends AppCompatActivity {

    public static final String EXTRA_MODE = "mode";
    public static final String EXTRA_TASK_ID = "task_id";
    public static final int MODE_CREATE = 0;
    public static final int MODE_EDIT = 1;

    private static final long[] REMINDER_OFFSETS = {
            0, 5 * 60 * 1000L, 15 * 60 * 1000L,
            30 * 60 * 1000L, 60 * 60 * 1000L, 24 * 60 * 60 * 1000L
    };

    private EditText editTitle;
    private EditText editDescription;
    private TextView textDueDate;
    private TextView textDueTime;
    private Spinner spinnerPriority;
    private Spinner spinnerReminder;
    private Button btnSave;
    private Button btnDelete;

    private int mode;
    private long taskId;
    private long selectedDueDateMillis;
    private int selectedHour;
    private int selectedMinute;
    private long selectedReminderOffset;

    private DatabaseHelper dbHelper;
    private SecurePreferences prefs;
    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault());
    private final SimpleDateFormat timeFormat =
            new SimpleDateFormat("h:mm a", Locale.getDefault());

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_task_detail);

        dbHelper = DatabaseHelper.getInstance(this);
        prefs = SecurePreferences.getInstance(this);

        editTitle = findViewById(R.id.edit_title);
        editDescription = findViewById(R.id.edit_description);
        textDueDate = findViewById(R.id.text_due_date);
        textDueTime = findViewById(R.id.text_due_time);
        spinnerPriority = findViewById(R.id.spinner_priority);
        spinnerReminder = findViewById(R.id.spinner_reminder);
        btnSave = findViewById(R.id.btn_save);
        btnDelete = findViewById(R.id.btn_delete);

        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.HOUR_OF_DAY, 1);
        selectedDueDateMillis = cal.getTimeInMillis();
        selectedHour = cal.get(Calendar.HOUR_OF_DAY);
        selectedMinute = cal.get(Calendar.MINUTE);
        updateDateDisplay();
        updateTimeDisplay();

        ArrayAdapter<CharSequence> priorityAdapter = ArrayAdapter.createFromResource(
                this, R.array.priority_items, android.R.layout.simple_spinner_item);
        priorityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerPriority.setAdapter(priorityAdapter);

        ArrayAdapter<CharSequence> reminderAdapter = ArrayAdapter.createFromResource(
                this, R.array.reminder_items, android.R.layout.simple_spinner_item);
        reminderAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerReminder.setAdapter(reminderAdapter);

        long defaultOffset = prefs.getDefaultReminderOffset();
        int defaultIdx = 0;
        for (int i = 0; i < REMINDER_OFFSETS.length; i++) {
            if (REMINDER_OFFSETS[i] == defaultOffset) { defaultIdx = i; break; }
        }
        spinnerReminder.setSelection(defaultIdx);
        selectedReminderOffset = REMINDER_OFFSETS[defaultIdx];

        spinnerReminder.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                selectedReminderOffset = REMINDER_OFFSETS[pos];
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        textDueDate.setOnClickListener(v -> showDatePicker());
        textDueTime.setOnClickListener(v -> showTimePicker());

        mode = getIntent().getIntExtra(EXTRA_MODE, MODE_CREATE);
        if (mode == MODE_EDIT) {
            taskId = getIntent().getLongExtra(EXTRA_TASK_ID, -1);
            loadTask(taskId);
            btnDelete.setVisibility(View.VISIBLE);
            setTitle(R.string.title_edit_task);
        } else {
            btnDelete.setVisibility(View.GONE);
            setTitle(R.string.title_add_task);
        }

        btnSave.setOnClickListener(v -> saveTask());
        btnDelete.setOnClickListener(v -> confirmDelete());
    }

    private void showDatePicker() {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(selectedDueDateMillis);
        new DatePickerDialog(this,
                (view, y, m, d) -> {
                    cal.set(y, m, d, selectedHour, selectedMinute);
                    selectedDueDateMillis = cal.getTimeInMillis();
                    updateDateDisplay();
                },
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void showTimePicker() {
        new TimePickerDialog(this,
                (view, h, m) -> {
                    selectedHour = h;
                    selectedMinute = m;
                    Calendar cal = Calendar.getInstance();
                    cal.setTimeInMillis(selectedDueDateMillis);
                    cal.set(Calendar.HOUR_OF_DAY, h);
                    cal.set(Calendar.MINUTE, m);
                    selectedDueDateMillis = cal.getTimeInMillis();
                    updateTimeDisplay();
                }, selectedHour, selectedMinute, false).show();
    }

    private void updateDateDisplay() {
        textDueDate.setText(dateFormat.format(new Date(selectedDueDateMillis)));
    }

    private void updateTimeDisplay() {
        textDueTime.setText(timeFormat.format(new Date(selectedDueDateMillis)));
    }

    private void loadTask(long id) {
        Task task = dbHelper.getTaskById(id);
        if (task == null) {
            Toast.makeText(this, "Task not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        editTitle.setText(task.getTitle());
        editDescription.setText(task.getDescription());
        if (task.getDueDateMillis() > 0) {
            selectedDueDateMillis = task.getDueDateMillis();
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(selectedDueDateMillis);
            selectedHour = cal.get(Calendar.HOUR_OF_DAY);
            selectedMinute = cal.get(Calendar.MINUTE);
            updateDateDisplay();
            updateTimeDisplay();
        }
        spinnerPriority.setSelection(task.getPriority());
        for (int i = 0; i < REMINDER_OFFSETS.length; i++) {
            if (REMINDER_OFFSETS[i] == task.getReminderOffsetMillis()) {
                spinnerReminder.setSelection(i);
                selectedReminderOffset = task.getReminderOffsetMillis();
                break;
            }
        }
    }

    private void saveTask() {
        String title = editTitle.getText().toString().trim();
        if (title.isEmpty()) {
            editTitle.setError(getString(R.string.hint_title));
            return;
        }

        if (selectedReminderOffset > 0 && android.os.Build.VERSION.SDK_INT >= 33) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(
                        new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 100);
                return;
            }
        }
        performSave(title);
    }

    private void performSave(String title) {
        String description = editDescription.getText().toString().trim();
        int priority = spinnerPriority.getSelectedItemPosition();

        if (mode == MODE_EDIT) {
            Task existing = dbHelper.getTaskById(taskId);
            if (existing != null) {
                Task updated = existing.toBuilder()
                        .title(title).description(description)
                        .dueDateMillis(selectedDueDateMillis)
                        .priority(priority)
                        .reminderOffsetMillis(selectedReminderOffset)
                        .build();
                dbHelper.updateTask(updated);
            }
            ReminderReceiver.cancelAlarm(this, taskId);
            NotificationHelper.cancelReminder(this, taskId);
            if (selectedReminderOffset > 0
                    && selectedDueDateMillis > System.currentTimeMillis() + selectedReminderOffset) {
                ReminderReceiver.scheduleAlarm(this, taskId, title,
                        selectedDueDateMillis - selectedReminderOffset);
            }
        } else {
            Task task = new Task.Builder()
                    .title(title).description(description)
                    .dueDateMillis(selectedDueDateMillis)
                    .priority(priority)
                    .reminderOffsetMillis(selectedReminderOffset)
                    .createdAtMillis(System.currentTimeMillis())
                    .build();
            long newId = dbHelper.insertTask(task);
            if (selectedReminderOffset > 0
                    && selectedDueDateMillis > System.currentTimeMillis() + selectedReminderOffset) {
                ReminderReceiver.scheduleAlarm(this, newId, title,
                        selectedDueDateMillis - selectedReminderOffset);
            }
        }
        setResult(RESULT_OK);
        finish();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        if (code == 100) {
            String title = editTitle.getText().toString().trim();
            if (!title.isEmpty()) performSave(title);
        }
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.confirm_delete)
                .setPositiveButton(R.string.btn_delete, (d, w) -> {
                    dbHelper.deleteTask(taskId);
                    ReminderReceiver.cancelAlarm(this, taskId);
                    NotificationHelper.cancelReminder(this, taskId);
                    setResult(RESULT_OK);
                    finish();
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }
}
