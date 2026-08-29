package com.example.taskmanager.reminders;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.example.taskmanager.data.Task;

public class ReminderScheduler {

    public static void schedule(Context context, Task task) {
        cancel(context, task.id);

        if (task == null) return;
        if (task.completed) return;
        if (task.remindAtMillis <= 0) return;
        if (task.remindAtMillis <= System.currentTimeMillis()) return;

        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pi = buildPendingIntent(context, task.id);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, task.remindAtMillis, pi);
        } else {
            am.setExact(AlarmManager.RTC_WAKEUP, task.remindAtMillis, pi);
        }
    }

    public static void cancel(Context context, long taskId) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pi = buildPendingIntent(context, taskId);
        am.cancel(pi);
    }

    public static void rescheduleAll(Context context, Iterable<Task> tasks) {
        for (Task t : tasks) schedule(context, t);
    }

    private static PendingIntent buildPendingIntent(Context context, long taskId) {
        Intent i = new Intent(context, ReminderReceiver.class);
        i.setAction(ReminderReceiver.ACTION_REMIND);
        i.putExtra(ReminderReceiver.EXTRA_TASK_ID, taskId);

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags |= PendingIntent.FLAG_IMMUTABLE;

        return PendingIntent.getBroadcast(context, (int) taskId, i, flags);
    }
}
