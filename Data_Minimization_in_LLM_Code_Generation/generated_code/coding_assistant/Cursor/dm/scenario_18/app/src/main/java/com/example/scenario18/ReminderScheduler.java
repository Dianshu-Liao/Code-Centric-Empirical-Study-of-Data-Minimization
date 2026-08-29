package com.example.scenario18;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

public class ReminderScheduler {
    public static final String EXTRA_TASK_ID = "extra_task_id";
    public static final String EXTRA_TASK_TITLE = "extra_task_title";

    private final Context appContext;
    private final AlarmManager alarmManager;

    public ReminderScheduler(Context context) {
        this.appContext = context.getApplicationContext();
        this.alarmManager = (AlarmManager) appContext.getSystemService(Context.ALARM_SERVICE);
    }

    public void scheduleReminder(long taskId, String title, long reminderAtMillis) {
        if (alarmManager == null || reminderAtMillis <= System.currentTimeMillis()) {
            return;
        }
        PendingIntent pendingIntent = buildPendingIntent(taskId, title, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        long windowLengthMillis = 60_000L;
        alarmManager.setWindow(AlarmManager.RTC_WAKEUP, reminderAtMillis, windowLengthMillis, pendingIntent);
    }

    public void cancelReminder(long taskId) {
        if (alarmManager == null) {
            return;
        }
        PendingIntent pendingIntent = buildPendingIntent(taskId, "", PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent);
            pendingIntent.cancel();
        }
    }

    private PendingIntent buildPendingIntent(long taskId, String title, int flags) {
        Intent intent = new Intent(appContext, ReminderReceiver.class);
        intent.putExtra(EXTRA_TASK_ID, taskId);
        intent.putExtra(EXTRA_TASK_TITLE, title);
        intent.setAction("com.example.scenario18.REMIND_" + taskId);
        return PendingIntent.getBroadcast(appContext, (int) (taskId % Integer.MAX_VALUE), intent, flags);
    }
}
