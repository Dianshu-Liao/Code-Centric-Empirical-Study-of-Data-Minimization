package com.example.taskmanager.reminder;

import android.content.Context;

import com.example.taskmanager.data.Task;
import com.example.taskmanager.data.TaskRepository;

import java.util.List;

/**
 * Reschedules already-persisted, still-future reminders after a device reboot.
 * This is the only consumer of RECEIVE_BOOT_COMPLETED; it reads a minimal
 * projection (id, title, reminderAt) and performs no network activity.
 */
public final class RebootRescheduler {

    private RebootRescheduler() { }

    public static void rescheduleAll(Context context) {
        TaskRepository repository = new TaskRepository(context);
        List<Task> tasks = repository.listWithFutureReminders();
        long now = System.currentTimeMillis();
        for (Task task : tasks) {
            if (task.reminderAt > now) {
                ReminderScheduler.schedule(context, task.id, task.title, task.reminderAt);
            }
        }
    }
}
