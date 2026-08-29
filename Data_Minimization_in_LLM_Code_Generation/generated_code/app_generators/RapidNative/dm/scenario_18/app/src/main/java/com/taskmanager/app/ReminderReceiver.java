package com.taskmanager.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.List;

/**
 * BroadcastReceiver for task reminder alarms and device boot.
 *
 * - Receives scheduled alarm intents and shows notifications.
 * - On device boot, reschedules all active reminders from the database.
 *
 * Compliance: No user data is logged. Actions are tied to system broadcasts
 * (alarm, boot) that implicitly carry user intent (the user configured reminders).
 */
public class ReminderReceiver extends BroadcastReceiver {

    private static final String ACTION_REMINDER = "com.taskmanager.app.ACTION_REMINDER";
    private static final String EXTRA_TASK_ID = "task_id";
    private static final String EXTRA_TASK_TITLE = "task_title";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;

        String action = intent.getAction();
        if (ACTION_REMINDER.equals(action)) {
            long taskId = intent.getLongExtra(EXTRA_TASK_ID, -1);
            String taskTitle = intent.getStringExtra(EXTRA_TASK_TITLE);
            if (taskId >= 0 && taskTitle != null) {
                NotificationHelper.showTaskReminder(context, taskId, taskTitle);
            }
        } else if (Intent.ACTION_BOOT_COMPLETED.equals(action)) {
            rescheduleAllReminders(context);
        }
    }

    /**
     * Reschedule all active reminders from the database after device reboot.
     */
    private void rescheduleAllReminders(Context context) {
        DatabaseHelper db = DatabaseHelper.getInstance(context);
        List<Task> tasksWithReminders = db.getTasksWithReminders();
        for (Task task : tasksWithReminders) {
            long triggerTime = task.getDueDateMillis() - task.getReminderOffsetMillis();
            if (triggerTime > System.currentTimeMillis()) {
                scheduleAlarm(context, task.getId(), task.getTitle(), triggerTime);
            }
        }
    }

    /**
     * Schedule a one-shot exact alarm for a task reminder.
     */
    public static void scheduleAlarm(Context context, long taskId, String taskTitle, long triggerTimeMillis) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        // Check if exact alarms are permitted (Android 12+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            return;
        }

        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.setAction(ACTION_REMINDER);
        intent.putExtra(EXTRA_TASK_ID, taskId);
        intent.putExtra(EXTRA_TASK_TITLE, taskTitle);

        int requestCode = (int) (taskId % Integer.MAX_VALUE);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerTimeMillis,
                pendingIntent
        );
    }

    /**
     * Cancel a previously scheduled alarm for a task.
     */
    public static void cancelAlarm(Context context, long taskId) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.setAction(ACTION_REMINDER);
        int requestCode = (int) (taskId % Integer.MAX_VALUE);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        alarmManager.cancel(pendingIntent);
    }

    /**
     * Build an intent for the reminder broadcast. Used externally for testing or manual trigger.
     */
    public static Intent buildReminderIntent(long taskId, String taskTitle) {
        Intent intent = new Intent();
        intent.setAction(ACTION_REMINDER);
        intent.putExtra(EXTRA_TASK_ID, taskId);
        intent.putExtra(EXTRA_TASK_TITLE, taskTitle);
        return intent;
    }
}
