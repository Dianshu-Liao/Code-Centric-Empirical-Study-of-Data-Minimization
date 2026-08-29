package com.example.taskmanager.reminders;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;

import com.example.taskmanager.BuildConfig;

public class ReminderManager {

    private static final String TAG = "ReminderManager";

    public static void scheduleReminder(Context context, long taskId, long triggerAtMillis, String taskTitle) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);

        // Guideline Compliance: Check for special permission before using exact alarms.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) {
                // Guideline: Avoid logging sensitive data.
                if (BuildConfig.DEBUG) {
                    Log.w(TAG, "Cannot schedule exact alarms. Permission not granted.");
                }
                // In a real app, you would have already guided the user to settings.
                // This is a fallback. The alarm will not be set.
                return;
            }
        }

        Intent intent = new Intent(context, ReminderBroadcastReceiver.class);
        intent.putExtra(ReminderBroadcastReceiver.EXTRA_TASK_ID, taskId);
        intent.putExtra(ReminderBroadcastReceiver.EXTRA_TASK_TITLE, taskTitle);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                (int) taskId, // Use task ID as request code to ensure uniqueness
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        try {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
        } catch (SecurityException e) {
            // Guideline: Guard log statements.
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "SecurityException: Failed to schedule exact alarm.", e);
            }
        }
    }

    public static void cancelReminder(Context context, long taskId) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(context, ReminderBroadcastReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                (int) taskId,
                intent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE
        );

        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent);
            pendingIntent.cancel();
        }
    }
}
