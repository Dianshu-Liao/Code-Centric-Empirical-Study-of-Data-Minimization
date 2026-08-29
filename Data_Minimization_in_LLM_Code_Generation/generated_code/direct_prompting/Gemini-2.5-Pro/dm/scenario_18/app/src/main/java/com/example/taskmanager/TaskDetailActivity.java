package com.example.taskmanager;

import android.Manifest;
import android.app.AlarmManager;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.taskmanager.data.TaskContract;
import com.example.taskmanager.reminders.ReminderManager;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class TaskDetailActivity extends AppCompatActivity {

    private static final String TAG = "TaskDetailActivity";
    private EditText mTitleEditText;
    private EditText mDescriptionEditText;
    private EditText mDueDateEditText;
    private Button mSaveButton;

    private Uri mCurrentTaskUri;
    private final Calendar mCalendar = Calendar.getInstance();
    private long mReminderTimeMillis = 0;

    // Guideline Compliance: Avoid centralized "request-all-on-launch" permission strategies.
    // This launcher requests the notification permission only when a reminder is being set.
    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    saveTask();
                } else {
                    Toast.makeText(this, "Notification permission denied. Reminder not set.", Toast.LENGTH_SHORT).show();
                    // Save task without reminder
                    mReminderTimeMillis = 0;
                    saveTask();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_task_detail);

        mTitleEditText = findViewById(R.id.edit_text_title);
        mDescriptionEditText = findViewById(R.id.edit_text_description);
        mDueDateEditText = findViewById(R.id.edit_text_due_date);
        mSaveButton = findViewById(R.id.button_save);

        Intent intent = getIntent();
        mCurrentTaskUri = intent.getData();

        if (mCurrentTaskUri == null) {
            setTitle("Add a New Task");
        } else {
            setTitle("Edit Task");
            // Load existing task data (not implemented for brevity, would use a CursorLoader)
        }

        mDueDateEditText.setOnClickListener(v -> showDateTimePicker());
        mSaveButton.setOnClickListener(v -> checkPermissionsAndSave());
    }

    private void showDateTimePicker() {
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            mCalendar.set(Calendar.YEAR, year);
            mCalendar.set(Calendar.MONTH, month);
            mCalendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);

            new TimePickerDialog(this, (timeView, hourOfDay, minute) -> {
                mCalendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
                mCalendar.set(Calendar.MINUTE, minute);
                mCalendar.set(Calendar.SECOND, 0);
                mCalendar.set(Calendar.MILLISECOND, 0);
                mReminderTimeMillis = mCalendar.getTimeInMillis();
                updateDueDateInView();
            }, mCalendar.get(Calendar.HOUR_OF_DAY), mCalendar.get(Calendar.MINUTE), true).show();
        }, mCalendar.get(Calendar.YEAR), mCalendar.get(Calendar.MONTH), mCalendar.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void updateDueDateInView() {
        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault());
        mDueDateEditText.setText(sdf.format(mCalendar.getTime()));
    }

    private void checkPermissionsAndSave() {
        // If no reminder is set, just save.
        if (mReminderTimeMillis == 0 || mReminderTimeMillis < System.currentTimeMillis()) {
            saveTask();
            return;
        }

        // Guideline Compliance: Each permission request is explicitly tied to a user-initiated feature.
        // 1. Check for Notification permission (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
                return; // The result callback will handle saving.
            }
        }

        // 2. Check for Exact Alarm permission (Android 12+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager alarmManager = getSystemService(AlarmManager.class);
            if (!alarmManager.canScheduleExactAlarms()) {
                showExactAlarmPermissionDialog();
                return; // User needs to grant permission manually.
            }
        }

        // All permissions granted, proceed to save.
        saveTask();
    }

    private void showExactAlarmPermissionDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Permission Required")
                .setMessage("To set precise reminders, this app needs permission to schedule exact alarms. Please grant this in the app settings.")
                .setPositiveButton("Go to Settings", (dialog, which) -> {
                    Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                    startActivity(intent);
                })
                .setNegativeButton("Cancel", (dialog, which) -> {
                    Toast.makeText(this, "Exact alarm permission denied. Reminder not set.", Toast.LENGTH_SHORT).show();
                    mReminderTimeMillis = 0;
                    saveTask();
                })
                .show();
    }

    private void saveTask() {
        String title = mTitleEditText.getText().toString().trim();
        String description = mDescriptionEditText.getText().toString().trim();

        if (title.isEmpty()) {
            Toast.makeText(this, "Title cannot be empty", Toast.LENGTH_SHORT).show();
            return;
        }

        ContentValues values = new ContentValues();
        values.put(TaskContract.TaskEntry.COLUMN_NAME_TITLE, title);
        values.put(TaskContract.TaskEntry.COLUMN_NAME_DESCRIPTION, description);
        values.put(TaskContract.TaskEntry.COLUMN_NAME_DUE_DATE, mReminderTimeMillis);

        if (mCurrentTaskUri == null) {
            Uri newUri = getContentResolver().insert(TaskContract.TaskEntry.CONTENT_URI, values);
            if (newUri != null && mReminderTimeMillis > System.currentTimeMillis()) {
                long newId = Long.parseLong(newUri.getLastPathSegment());
                ReminderManager.scheduleReminder(this, newId, mReminderTimeMillis, title);
            }
        } else {
            int rowsAffected = getContentResolver().update(mCurrentTaskUri, values, null, null);
            if (rowsAffected > 0 && mReminderTimeMillis > System.currentTimeMillis()) {
                long id = Long.parseLong(mCurrentTaskUri.getLastPathSegment());
                ReminderManager.scheduleReminder(this, id, mReminderTimeMillis, title);
            }
        }

        finish();
    }
}
