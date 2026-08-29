package com.example.taskmanager.reminders;

import android.app.AlertDialog;
import android.content.Context;

import androidx.annotation.NonNull;

import com.example.taskmanager.R;
import com.example.taskmanager.data.Task;
import com.example.taskmanager.data.TaskRepository;

import java.text.DateFormat;
import java.util.Date;
import java.util.List;

/**
 * Data minimization:
 * - No background scheduling, no boot receivers, no notifications permission.
 * - Reminders are checked only when the user opens/returns to the app.
 */
public class InAppReminderScheduler {

    private final Context context;
    private final TaskRepository repo;
    private final DateFormat dateFormat = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);

    public InAppReminderScheduler(@NonNull Context context, @NonNull TaskRepository repo) {
        this.context = context;
        this.repo = repo;
    }

    public void checkAndShowDueReminders() {
        long now = System.currentTimeMillis();
        List<Task> due = repo.listDueReminders(now);
        if (due.isEmpty()) return;

        // Show one dialog at a time; clear reminder to avoid repeated prompts.
        Task t = due.get(0);

        new AlertDialog.Builder(context)
                .setTitle(R.string.reminder_title)
                .setMessage(context.getString(R.string.reminder_message,
                        t.title,
                        dateFormat.format(new Date(t.reminderAt))
                ))
                .setPositiveButton(R.string.ok, (d, which) -> repo.clearReminder(t.id))
                .setNegativeButton(R.string.snooze_10m, (d, which) -> {
                    // Snooze: minimal update, no extra data stored.
                    repo.updateTask(t.id, t.title, t.notes, System.currentTimeMillis() + 10 * 60_000L);
                })
                .setOnCancelListener(d -> repo.clearReminder(t.id))
                .show();
    }
}
