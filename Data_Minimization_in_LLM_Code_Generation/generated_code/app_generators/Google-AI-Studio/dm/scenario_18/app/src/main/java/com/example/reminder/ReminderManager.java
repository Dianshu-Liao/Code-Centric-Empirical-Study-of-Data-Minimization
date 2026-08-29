package com.example.reminder;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.example.model.Task;
import com.example.util.Logger;

/**
 * Manages alarm scheduling for task reminders.
 * Only requested when explicitly enabled by user interaction.
 */
public class ReminderManager {

    private static final String TAG = "ReminderManager";
    private final Context context;
    private final AlarmManager alarmManager;

    public ReminderManager(Context context) {
        this.context = context.getApplicationContext();
        this.alarmManager = (AlarmManager) this.context.getSystemService(Context.ALARM_SERVICE);
    }

    public void scheduleReminder(Task task) {
        if (task == null || task.getDueDate() <= System.currentTimeMillis() || alarmManager == null) return;

        Intent intent = new Intent(context, TaskReminderReceiver.class);
        intent.putExtra(TaskReminderReceiver.EXTRA_TASK_ID, task.getId());
        intent.putExtra(TaskReminderReceiver.EXTRA_TASK_TITLE, task.getTitle());

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context, (int) task.getId(), intent, flags
        );

        try {
            alarmManager.set(AlarmManager.RTC_WAKEUP, task.getDueDate(), pendingIntent);
            Logger.d(TAG, "Scheduled reminder for task id: " + task.getId());
        } catch (Exception e) {
            Logger.e(TAG, "Failed to schedule alarm", e);
        }
    }

    public void cancelReminder(long taskId) {
        if (alarmManager == null) return;

        Intent intent = new Intent(context, TaskReminderReceiver.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context, (int) taskId, intent, flags
        );

        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent);
            pendingIntent.cancel();
            Logger.d(TAG, "Cancelled reminder for task id: " + taskId);
        }
    }
}
