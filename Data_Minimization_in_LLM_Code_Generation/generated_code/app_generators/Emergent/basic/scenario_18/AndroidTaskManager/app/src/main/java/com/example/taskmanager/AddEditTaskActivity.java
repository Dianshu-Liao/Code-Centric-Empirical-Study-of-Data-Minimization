package com.example.taskmanager;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.taskmanager.db.TaskDao;
import com.example.taskmanager.model.Task;
import com.example.taskmanager.prefs.PreferenceManager;
import com.example.taskmanager.reminder.ReminderScheduler;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;

import java.text.DateFormat;
import java.util.Calendar;
import java.util.Date;

/**
 * Screen for creating a new task or editing an existing one.
 */
public class AddEditTaskActivity extends AppCompatActivity {

    public static final String EXTRA_TASK_ID = "extra_task_id";

    private TaskDao taskDao;
    private PreferenceManager prefs;

    private TextInputEditText titleInput;
    private TextInputEditText descriptionInput;
    private Spinner prioritySpinner;
    private TextView dueDateText;
    private SwitchMaterial reminderSwitch;
    private View reminderRow;
    private TextView reminderText;

    private long taskId = 0;
    private long dueDateMillis = 0;
    private long reminderMillis = 0;
    private long existingCreatedAt = 0;
    private boolean existingCompleted = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_task);

        taskDao = new TaskDao(this);
        prefs = new PreferenceManager(this);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        titleInput = findViewById(R.id.input_title);
        descriptionInput = findViewById(R.id.input_description);
        prioritySpinner = findViewById(R.id.spinner_priority);
        dueDateText = findViewById(R.id.text_due_date);
        reminderSwitch = findViewById(R.id.switch_reminder);
        reminderRow = findViewById(R.id.row_reminder_time);
        reminderText = findViewById(R.id.text_reminder_time);

        ArrayAdapter<CharSequence> priorityAdapter = ArrayAdapter.createFromResource(
                this, R.array.priority_levels, android.R.layout.simple_spinner_item);
        priorityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        prioritySpinner.setAdapter(priorityAdapter);

        findViewById(R.id.button_pick_due_date).setOnClickListener(v -> pickDueDate());
        dueDateText.setOnClickListener(v -> pickDueDate());
        findViewById(R.id.button_clear_due_date).setOnClickListener(v -> {
            dueDateMillis = 0;
            renderDueDate();
        });

        reminderSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            reminderRow.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            if (isChecked && reminderMillis == 0) {
                pickReminder();
            } else if (!isChecked) {
                reminderMillis = 0;
            }
        });
        reminderText.setOnClickListener(v -> pickReminder());

        MaterialButton saveButton = findViewById(R.id.button_save);
        saveButton.setOnClickListener(v -> saveTask());

        taskId = getIntent().getLongExtra(EXTRA_TASK_ID, 0);
        if (taskId > 0) {
            setTitle(R.string.title_edit_task);
            loadTask();
        } else {
            setTitle(R.string.title_add_task);
            prioritySpinner.setSelection(prefs.getDefaultPriority());
        }

        renderDueDate();
        renderReminder();
    }

    private void loadTask() {
        Task task = taskDao.getById(taskId);
        if (task == null) {
            finish();
            return;
        }
        existingCreatedAt = task.getCreatedAt();
        existingCompleted = task.isCompleted();

        titleInput.setText(task.getTitle());
        descriptionInput.setText(task.getDescription());
        prioritySpinner.setSelection(task.getPriority());

        dueDateMillis = task.getDueDate();
        reminderMillis = task.getReminderTime();

        boolean hasReminder = task.hasReminder();
        reminderSwitch.setChecked(hasReminder);
        reminderRow.setVisibility(hasReminder ? View.VISIBLE : View.GONE);
    }

    private void pickDueDate() {
        final Calendar calendar = Calendar.getInstance();
        if (dueDateMillis > 0) {
            calendar.setTimeInMillis(dueDateMillis);
        }
        DatePickerDialog dialog = new DatePickerDialog(this,
                (view, year, month, dayOfMonth) -> {
                    Calendar picked = Calendar.getInstance();
                    picked.set(Calendar.YEAR, year);
                    picked.set(Calendar.MONTH, month);
                    picked.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    picked.set(Calendar.HOUR_OF_DAY, 9);
                    picked.set(Calendar.MINUTE, 0);
                    picked.set(Calendar.SECOND, 0);
                    picked.set(Calendar.MILLISECOND, 0);
                    dueDateMillis = picked.getTimeInMillis();
                    renderDueDate();
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH));
        dialog.show();
    }

    private void pickReminder() {
        final Calendar calendar = Calendar.getInstance();
        if (reminderMillis > 0) {
            calendar.setTimeInMillis(reminderMillis);
        }
        DatePickerDialog dateDialog = new DatePickerDialog(this,
                (view, year, month, dayOfMonth) -> {
                    calendar.set(Calendar.YEAR, year);
                    calendar.set(Calendar.MONTH, month);
                    calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);

                    TimePickerDialog timeDialog = new TimePickerDialog(this,
                            (timeView, hourOfDay, minute) -> {
                                calendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
                                calendar.set(Calendar.MINUTE, minute);
                                calendar.set(Calendar.SECOND, 0);
                                calendar.set(Calendar.MILLISECOND, 0);
                                reminderMillis = calendar.getTimeInMillis();
                                renderReminder();
                            },
                            calendar.get(Calendar.HOUR_OF_DAY),
                            calendar.get(Calendar.MINUTE),
                            true);
                    timeDialog.show();
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH));
        dateDialog.show();
    }

    private void renderDueDate() {
        if (dueDateMillis > 0) {
            DateFormat df = DateFormat.getDateInstance(DateFormat.MEDIUM);
            dueDateText.setText(df.format(new Date(dueDateMillis)));
        } else {
            dueDateText.setText(R.string.no_due_date);
        }
    }

    private void renderReminder() {
        if (reminderMillis > 0) {
            DateFormat df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
            reminderText.setText(df.format(new Date(reminderMillis)));
        } else {
            reminderText.setText(R.string.tap_to_set_reminder);
        }
    }

    private void saveTask() {
        String title = titleInput.getText() == null ? "" : titleInput.getText().toString().trim();
        if (TextUtils.isEmpty(title)) {
            Snackbar.make(titleInput, R.string.error_title_required, Snackbar.LENGTH_SHORT).show();
            return;
        }

        String description = descriptionInput.getText() == null
                ? "" : descriptionInput.getText().toString().trim();
        int priority = prioritySpinner.getSelectedItemPosition();

        long effectiveReminder = reminderSwitch.isChecked() ? reminderMillis : 0;

        Task task = new Task();
        task.setId(taskId);
        task.setTitle(title);
        task.setDescription(description);
        task.setPriority(priority);
        task.setDueDate(dueDateMillis);
        task.setReminderTime(effectiveReminder);

        if (taskId > 0) {
            task.setCreatedAt(existingCreatedAt);
            task.setCompleted(existingCompleted);
            taskDao.update(task);
        } else {
            task.setCreatedAt(System.currentTimeMillis());
            task.setCompleted(false);
            long newId = taskDao.insert(task);
            task.setId(newId);
        }

        // (Re)schedule or cancel the reminder as appropriate.
        ReminderScheduler.cancel(this, task.getId());
        if (task.hasReminder() && !task.isCompleted()) {
            ReminderScheduler.schedule(this, task);
        }

        setResult(RESULT_OK);
        finish();
    }
}
