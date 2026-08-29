package com.example.taskmanager.reminder;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/**
 * Schedules exact task reminders through AlarmManager.
 *
 * Data-minimization: only the task id and title are ever placed in the alarm
 * intent — no notes or other attributes are bundled in. The exact-alarm
 * capability is checked at runtime and never silently escalated.
 */
public class ReminderScheduler {

    public static final String ACTION_FIRE = "com.example.taskmanager.ACTION_REMINDER";
    public static final String EXTRA_TASK_ID = "task_id";
    public static final String EXTRA_TITLE = "task_title";

    /** Called only from a user-initiated "set reminder" flow. */
    public static boolean schedule(Context context, long taskId, String title, long triggerAtMs) {
        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return false;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                && !alarmManager.canScheduleExactAlarms()) {
            // Permission not granted; caller routes the user to settings.
            return false;
        }
        alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent(context, taskId, title));
        return true;
    }

    public static void cancel(Context context, long taskId, String title) {
        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager != null) {
            alarmManager.cancel(pendingIntent(context, taskId, title));
        }
    }

    private static PendingIntent pendingIntent(Context context, long taskId, String title) {
        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.setAction(ACTION_FIRE);
        intent.putExtra(EXTRA_TASK_ID, taskId);
        intent.putExtra(EXTRA_TITLE, title);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(context, (int) taskId, intent, flags);
    }
}
