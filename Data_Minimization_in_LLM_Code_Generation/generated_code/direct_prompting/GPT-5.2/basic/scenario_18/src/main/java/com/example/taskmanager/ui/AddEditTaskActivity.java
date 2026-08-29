package com.example.taskmanager.ui;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Switch;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.taskmanager.R;
import com.example.taskmanager.data.Task;
import com.example.taskmanager.data.TaskRepository;
import com.example.taskmanager.reminders.ReminderScheduler;
import com.example.taskmanager.util.TimeUtils;

import java.util.Calendar;

public class AddEditTaskActivity extends AppCompatActivity {

    public static final String EXTRA_TASK_ID = "extra_task_id";

    private TaskRepository repo;
    private Task task;

    private EditText editTitle;
    private EditText editNotes;
    private TextView textDue;
    private TextView textRemind;
    private Switch switchCompleted;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit);

        repo = new TaskRepository(this);

        editTitle = findViewById(R.id.editTitle);
        editNotes = findViewById(R.id.editNotes);
        textDue = findViewById(R.id.textDueValue);
        textRemind = findViewById(R.id.textRemindValue);
        switchCompleted = findViewById(R.id.switchCompleted);

        Button btnPickDue = findViewById(R.id.btnPickDue);
        Button btnClearDue = findViewById(R.id.btnClearDue);
        Button btnPickRemind = findViewById(R.id.btnPickRemind);
        Button btnClearRemind = findViewById(R.id.btnClearRemind);
        Button btnSave = findViewById(R.id.btnSave);
        Button btnCancel = findViewById(R.id.btnCancel);

        long id = getIntent().getLongExtra(EXTRA_TASK_ID, -1);
        if (id > 0) {
            task = repo.getById(id);
            if (task == null) task = new Task();
        } else {
            task = new Task();
        }

        bind();

        btnPickDue.setOnClickListener(v -> pickDateTime(task.dueAtMillis, millis -> {
            task.dueAtMillis = millis;
            bind();
        }));

        btnClearDue.setOnClickListener(v -> {
            task.dueAtMillis = 0;
            bind();
        });

        btnPickRemind.setOnClickListener(v -> pickDateTime(task.remindAtMillis, millis -> {
            task.remindAtMillis = millis;
            bind();
        }));

        btnClearRemind.setOnClickListener(v -> {
            task.remindAtMillis = 0;
            bind();
        });

        btnSave.setOnClickListener(v -> save());

        btnCancel.setOnClickListener(v -> finish());
    }

    private void bind() {
        editTitle.setText(task.title == null ? "" : task.title);
        editNotes.setText(task.notes == null ? "" : task.notes);
        textDue.setText(TimeUtils.formatDateTime(task.dueAtMillis));
        textRemind.setText(TimeUtils.formatDateTime(task.remindAtMillis));
        switchCompleted.setChecked(task.completed);
    }

    private void save() {
        String title = editTitle.getText().toString().trim();
        if (TextUtils.isEmpty(title)) {
            new AlertDialog.Builder(this)
                    .setTitle("Missing title")
                    .setMessage("Please enter a task title.")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }

        task.title = title;
        task.notes = editNotes.getText().toString().trim();
        task.completed = switchCompleted.isChecked();

        if (task.completed) task.remindAtMillis = 0;

        boolean isNew = task.id <= 0;
        if (isNew) repo.insert(task);
        else repo.update(task);

        ReminderScheduler.schedule(this, task);
        finish();
    }

    private interface DateTimeCallback {
        void onPicked(long millis);
    }

    private void pickDateTime(long initialMillis, DateTimeCallback cb) {
        final Calendar cal = Calendar.getInstance();
        if (initialMillis > 0) cal.setTimeInMillis(initialMillis);

        int year = cal.get(Calendar.YEAR);
        int month = cal.get(Calendar.MONTH);
        int day = cal.get(Calendar.DAY_OF_MONTH);

        new DatePickerDialog(this, (view, y, m, d) -> {
            cal.set(Calendar.YEAR, y);
            cal.set(Calendar.MONTH, m);
            cal.set(Calendar.DAY_OF_MONTH, d);

            int hour = cal.get(Calendar.HOUR_OF_DAY);
            int minute = cal.get(Calendar.MINUTE);

            new TimePickerDialog(this, (tp, h, min) -> {
                cal.set(Calendar.HOUR_OF_DAY, h);
                cal.set(Calendar.MINUTE, min);
                cal.set(Calendar.SECOND, 0);
                cal.set(Calendar.MILLISECOND, 0);
                cb.onPicked(cal.getTimeInMillis());
            }, hour, minute, false).show();

        }, year, month, day).show();
    }
}
