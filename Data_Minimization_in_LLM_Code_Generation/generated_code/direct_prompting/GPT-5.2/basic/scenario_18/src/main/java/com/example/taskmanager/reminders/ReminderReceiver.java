package com.example.taskmanager.reminders;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.example.taskmanager.data.Task;
import com.example.taskmanager.data.TaskRepository;
import com.example.taskmanager.prefs.Prefs;

public class ReminderReceiver extends BroadcastReceiver {
    public static final String ACTION_REMIND = "com.example.taskmanager.ACTION_REMIND";
    public static final String EXTRA_TASK_ID = "extra_task_id";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!Prefs.notificationsEnabled(context)) return;

        long taskId = intent.getLongExtra(EXTRA_TASK_ID, -1);
        if (taskId <= 0) return;

        TaskRepository repo = new TaskRepository(context);
        Task t = repo.getById(taskId);
        if (t == null) return;
        if (t.completed) return;

        int notificationId = (int) (taskId & 0x7fffffff);
        String title = "Task reminder";
        String text = t.title;

        NotificationUtils.showReminder(context, notificationId, title, text);

        // One-shot reminder; clear remindAt to avoid re-firing after reboot reschedule.
        t.remindAtMillis = 0;
        repo.update(t);
        ReminderScheduler.cancel(context, taskId);
    }
}
