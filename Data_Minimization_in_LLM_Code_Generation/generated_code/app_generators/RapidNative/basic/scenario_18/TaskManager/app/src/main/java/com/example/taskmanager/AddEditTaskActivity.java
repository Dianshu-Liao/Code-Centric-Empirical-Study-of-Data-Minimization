package com.example.taskmanager;

import android.app.AlarmManager;
import android.app.DatePickerDialog;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.preference.PreferenceManager;

import java.util.Calendar;

public class AddEditTaskActivity extends AppCompatActivity {

    private static final String PREF_DEFAULT_REMINDER = "default_reminder_minutes";

    private EditText titleEdit;
    private EditText descriptionEdit;
    private Spinner prioritySpinner;
    private TextView dueDateText;
    private TextView reminderText;
    private CheckBox reminderCheckBox;

    private TaskDatabaseHelper dbHelper;
    private long taskId = -1;
    private long dueDateMillis = 0;
    private long reminderMillis = 0;

    private Calendar dueDateCalendar;
    private Calendar reminderCalendar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_task);

        dbHelper = new TaskDatabaseHelper(this);

        titleEdit = findViewById(R.id.edit_task_title);
        descriptionEdit = findViewById(R.id.edit_task_description);
        prioritySpinner = findViewById(R.id.spinner_priority);
        dueDateText = findViewById(R.id.text_due_date);
        reminderText = findViewById(R.id.text_reminder);
        reminderCheckBox = findViewById(R.id.checkbox_reminder);

        // Priority spinner setup
        ArrayAdapter<String> priorityAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                new String[]{"Low", "Medium", "High"});
        priorityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        prioritySpinner.setAdapter(priorityAdapter);

        // Check if editing an existing task
        Intent intent = getIntent();
        taskId = intent.getLongExtra("task_id", -1);
        if (taskId != -1) {
            setTitle("Edit Task");
            titleEdit.setText(intent.getStringExtra("task_title"));
            descriptionEdit.setText(intent.getStringExtra("task_description"));
            prioritySpinner.setSelection(intent.getIntExtra("task_priority", 0));

            dueDateMillis = intent.getLongExtra("task_due_date", 0);
            if (dueDateMillis > 0) {
                dueDateCalendar = Calendar.getInstance();
                dueDateCalendar.setTimeInMillis(dueDateMillis);
                updateDueDateDisplay();
            }

            reminderMillis = intent.getLongExtra("task_reminder", 0);
            if (reminderMillis > 0) {
                reminderCalendar = Calendar.getInstance();
                reminderCalendar.setTimeInMillis(reminderMillis);
                reminderCheckBox.setChecked(true);
                reminderText.setVisibility(View.VISIBLE);
                updateReminderDisplay();
            }
        } else {
            setTitle("New Task");
            // Apply default reminder preference
            SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
            String defaultReminder = prefs.getString(PREF_DEFAULT_REMINDER, "0");
            int minutes = Integer.parseInt(defaultReminder);
            if (minutes > 0) {
                reminderCheckBox.setChecked(true);
                reminderText.setVisibility(View.VISIBLE);
                reminderCalendar = Calendar.getInstance();
                reminderCalendar.add(Calendar.MINUTE, minutes);
                reminderMillis = reminderCalendar.getTimeInMillis();
                updateReminderDisplay();
            }
        }

        // Due date picker
        dueDateText.setOnClickListener(v -> showDatePicker());

        // Reminder checkbox toggle
        reminderCheckBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            reminderText.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            if (isChecked && reminderCalendar == null) {
                // Default: 30 minutes before due date, or 30 min from now
                reminderCalendar = Calendar.getInstance();
                if (dueDateCalendar != null) {
                    reminderCalendar.setTimeInMillis(dueDateCalendar.getTimeInMillis());
                    reminderCalendar.add(Calendar.MINUTE, -30);
                } else {
                    reminderCalendar.add(Calendar.MINUTE, 30);
                }
                reminderMillis = reminderCalendar.getTimeInMillis();
                updateReminderDisplay();
            } else if (!isChecked) {
                reminderMillis = 0;
            }
        });

        // Reminder time picker
        reminderText.setOnClickListener(v -> showReminderPicker());
    }

    private void showDatePicker() {
        Calendar cal = (dueDateCalendar != null) ? dueDateCalendar : Calendar.getInstance();
        DatePickerDialog datePicker = new DatePickerDialog(this,
                (view, year, month, dayOfMonth) -> {
                    if (dueDateCalendar == null) {
                        dueDateCalendar = Calendar.getInstance();
                    }
                    dueDateCalendar.set(Calendar.YEAR, year);
                    dueDateCalendar.set(Calendar.MONTH, month);
                    dueDateCalendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    dueDateCalendar.set(Calendar.HOUR_OF_DAY, 23);
                    dueDateCalendar.set(Calendar.MINUTE, 59);
                    dueDateMillis = dueDateCalendar.getTimeInMillis();
                    updateDueDateDisplay();
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH));
        datePicker.show();
    }

    private void showReminderPicker() {
        Calendar cal = (reminderCalendar != null) ? reminderCalendar : Calendar.getInstance();
        TimePickerDialog timePicker = new TimePickerDialog(this,
                (view, hourOfDay, minute) -> {
                    if (reminderCalendar == null) {
                        reminderCalendar = Calendar.getInstance();
                    }
                    reminderCalendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
                    reminderCalendar.set(Calendar.MINUTE, minute);
                    reminderCalendar.set(Calendar.SECOND, 0);
                    reminderMillis = reminderCalendar.getTimeInMillis();
                    updateReminderDisplay();
                },
                cal.get(Calendar.HOUR_OF_DAY),
                cal.get(Calendar.MINUTE),
                false);
        timePicker.show();
    }

    private void updateDueDateDisplay() {
        if (dueDateCalendar != null) {
            java.text.SimpleDateFormat sdf =
                    new java.text.SimpleDateFormat("EEE, MMM dd, yyyy", java.util.Locale.getDefault());
            dueDateText.setText(sdf.format(dueDateCalendar.getTime()));
        }
    }

    private void updateReminderDisplay() {
        if (reminderCalendar != null) {
            java.text.SimpleDateFormat sdf =
                    new java.text.SimpleDateFormat("EEE, MMM dd, yyyy  hh:mm a",
                            java.util.Locale.getDefault());
            reminderText.setText(sdf.format(reminderCalendar.getTime()));
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_save, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_save) {
            saveTask();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void saveTask() {
        String title = titleEdit.getText().toString().trim();
        if (title.isEmpty()) {
            titleEdit.setError("Title is required");
            return;
        }

        int priority = prioritySpinner.getSelectedItemPosition();

        if (taskId == -1) {
            // New task
            Task task = new Task(title,
                    descriptionEdit.getText().toString().trim(),
                    priority, dueDateMillis, reminderMillis);
            long newId = dbHelper.insertTask(task);
            task.setId(newId);
            scheduleReminder(task);
        } else {
            // Update existing task
            Task task = dbHelper.getTaskById(taskId);
            if (task != null) {
                cancelExistingReminder(task);
                task.setTitle(title);
                task.setDescription(descriptionEdit.getText().toString().trim());
                task.setPriority(priority);
                task.setDueDateMillis(dueDateMillis);
                task.setReminderMillis(reminderMillis);
                dbHelper.updateTask(task);
                scheduleReminder(task);
            }
        }

        Toast.makeText(this, "Task saved", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void scheduleReminder(Task task) {
        if (task.getReminderMillis() > System.currentTimeMillis()) {
            AlarmManager alarmManager =
                    (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            Intent intent = new Intent(this, ReminderReceiver.class);
            intent.putExtra("task_id", task.getId());

            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    this, (int) task.getId(), intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            if (alarmManager != null) {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP,
                        task.getReminderMillis(), pendingIntent);
            }
        }
    }

    private void cancelExistingReminder(Task task) {
        AlarmManager alarmManager =
                (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, ReminderReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this, (int) task.getId(), intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (alarmManager != null) {
            alarmManager.cancel(pendingIntent);
        }
    }
}
