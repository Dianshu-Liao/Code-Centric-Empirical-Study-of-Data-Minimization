package com.example;

import android.Manifest;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.db.TaskRepository;
import com.example.model.Task;
import com.example.model.UserPreferences;
import com.example.reminder.ReminderManager;
import com.example.security.SecurePreferencesManager;
import com.example.ui.TaskAdapter;
import com.example.util.Logger;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.Calendar;
import java.util.List;

/**
 * Main Activity for Task Manager.
 * Complies with Data Minimization guidelines:
 * - Performs automatic TTL purging on launch based on user retention preferences.
 * - Requests permissions only when explicitly triggered by a user action (e.g. scheduling reminders).
 */
public class MainActivity extends AppCompatActivity implements TaskAdapter.OnTaskActionListener {

    private static final String TAG = "MainActivity";
    private static final int PERMISSION_REQUEST_CODE_NOTIF = 1001;

    private TaskRepository repository;
    private SecurePreferencesManager preferencesManager;
    private ReminderManager reminderManager;

    private TaskAdapter adapter;
    private RecyclerView recyclerView;
    private TextView tvEmpty;
    private Button btnFilterAll, btnFilterActive, btnFilterCompleted;

    private Boolean currentFilter = null; // null = All, false = Active, true = Completed
    private Task pendingReminderTask = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repository = new TaskRepository(this);
        preferencesManager = new SecurePreferencesManager(this);
        reminderManager = new ReminderManager(this);

        // Data Minimization: Run TTL purge on startup according to retention policy
        UserPreferences prefs = preferencesManager.getUserPreferences();
        repository.purgeExpiredTasks(prefs.getAutoDeleteCompletedDays());

        initViews();
        loadTasks();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadTasks();
    }

    private void initViews() {
        recyclerView = findViewById(R.id.recycler_tasks);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TaskAdapter(this);
        recyclerView.setAdapter(adapter);

        tvEmpty = findViewById(R.id.tv_empty);
        btnFilterAll = findViewById(R.id.btn_filter_all);
        btnFilterActive = findViewById(R.id.btn_filter_active);
        btnFilterCompleted = findViewById(R.id.btn_filter_completed);

        ImageButton btnSettings = findViewById(R.id.btn_settings);
        btnSettings.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, SettingsActivity.class);
            startActivity(intent);
        });

        FloatingActionButton fabAddTask = findViewById(R.id.fab_add_task);
        fabAddTask.setOnClickListener(v -> showTaskDialog(null));

        btnFilterAll.setOnClickListener(v -> setFilter(null));
        btnFilterActive.setOnClickListener(v -> setFilter(false));
        btnFilterCompleted.setOnClickListener(v -> setFilter(true));
    }

    private void setFilter(Boolean filter) {
        this.currentFilter = filter;
        loadTasks();
    }

    private void loadTasks() {
        List<Task> tasks = repository.getTasks(currentFilter, 100);
        adapter.setTasks(tasks);

        if (tasks.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    private void showTaskDialog(final Task existingTask) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_task, null);
        builder.setView(view);

        final TextView tvDialogTitle = view.findViewById(R.id.tv_dialog_title);
        final EditText etTitle = view.findViewById(R.id.et_title);
        final EditText etDescription = view.findViewById(R.id.et_description);
        final RadioGroup rgPriority = view.findViewById(R.id.rg_priority);
        final RadioButton rbLow = view.findViewById(R.id.rb_low);
        final RadioButton rbMedium = view.findViewById(R.id.rb_medium);
        final RadioButton rbHigh = view.findViewById(R.id.rb_high);
        final Button btnPickDate = view.findViewById(R.id.btn_pick_date);
        final CheckBox cbReminder = view.findViewById(R.id.cb_reminder);

        final Calendar selectedCalendar = Calendar.getInstance();
        final boolean[] dateSelected = {false};

        if (existingTask != null) {
            tvDialogTitle.setText(R.string.edit_task);
            etTitle.setText(existingTask.getTitle());
            etDescription.setText(existingTask.getDescription());
            if (existingTask.getPriority() == 1) rbLow.setChecked(true);
            else if (existingTask.getPriority() == 3) rbHigh.setChecked(true);
            else rbMedium.setChecked(true);

            if (existingTask.getDueDate() > 0) {
                selectedCalendar.setTimeInMillis(existingTask.getDueDate());
                btnPickDate.setText("Due: " + selectedCalendar.getTime().toString());
                dateSelected[0] = true;
            }
        }

        btnPickDate.setOnClickListener(v -> {
            Calendar now = Calendar.getInstance();
            new DatePickerDialog(MainActivity.this, (datePicker, year, month, dayOfMonth) -> {
                selectedCalendar.set(Calendar.YEAR, year);
                selectedCalendar.set(Calendar.MONTH, month);
                selectedCalendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);

                new TimePickerDialog(MainActivity.this, (timePicker, hourOfDay, minute) -> {
                    selectedCalendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
                    selectedCalendar.set(Calendar.MINUTE, minute);
                    selectedCalendar.set(Calendar.SECOND, 0);

                    dateSelected[0] = true;
                    btnPickDate.setText("Due: " + selectedCalendar.getTime().toString());
                }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), true).show();

            }, now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH)).show();
        });

        builder.setPositiveButton(R.string.save, (dialog, which) -> {
            String title = etTitle.getText().toString().trim();
            String description = etDescription.getText().toString().trim();

            if (title.isEmpty()) {
                Toast.makeText(MainActivity.this, "Title cannot be empty", Toast.LENGTH_SHORT).show();
                return;
            }

            int priority = 2;
            int checkedId = rgPriority.getCheckedRadioButtonId();
            if (checkedId == R.id.rb_low) priority = 1;
            else if (checkedId == R.id.rb_high) priority = 3;

            long dueDate = dateSelected[0] ? selectedCalendar.getTimeInMillis() : 0;

            Task task = existingTask != null ? existingTask : new Task();
            task.setTitle(title);
            task.setDescription(description);
            task.setPriority(priority);
            task.setDueDate(dueDate);

            if (existingTask != null) {
                repository.updateTask(task);
            } else {
                long newId = repository.addTask(task);
                task.setId(newId);
            }

            if (cbReminder.isChecked() && dueDate > System.currentTimeMillis()) {
                checkAndScheduleReminder(task);
            }

            loadTasks();
        });

        builder.setNegativeButton(R.string.cancel, null);
        builder.create().show();
    }

    private void checkAndScheduleReminder(Task task) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                pendingReminderTask = task;
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, PERMISSION_REQUEST_CODE_NOTIF);
                return;
            }
        }
        reminderManager.scheduleReminder(task);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE_NOTIF) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                if (pendingReminderTask != null) {
                    reminderManager.scheduleReminder(pendingReminderTask);
                    pendingReminderTask = null;
                }
            } else {
                Toast.makeText(this, "Notification permission denied. Reminders will not alert.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    public void onTaskCompletedChanged(Task task, boolean isCompleted) {
        task.setCompleted(isCompleted);
        if (isCompleted) {
            // Set TTL expiry timestamp when task is completed
            int retentionDays = preferencesManager.getUserPreferences().getAutoDeleteCompletedDays();
            task.setExpiresAt(System.currentTimeMillis() + (retentionDays * 86400000L));
        } else {
            task.setExpiresAt(0);
        }
        repository.updateTask(task);
        loadTasks();
    }

    @Override
    public void onTaskClick(Task task) {
        showTaskDialog(task);
    }

    @Override
    public void onTaskDelete(Task task) {
        repository.deleteTask(task.getId());
        reminderManager.cancelReminder(task.getId());
        loadTasks();
    }
}
