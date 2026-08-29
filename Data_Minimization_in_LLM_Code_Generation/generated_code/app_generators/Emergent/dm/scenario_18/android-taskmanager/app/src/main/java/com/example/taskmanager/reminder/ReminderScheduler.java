package com.example.taskmanager.reminder;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.example.taskmanager.util.SecureLog;

/**
 * Schedules/cancels exact due-time alarms. Only invoked from user-initiated
 * flows (saving/deleting a task, or the boot re-arm).
 *
 * Data-minimization: the alarm {@link Intent} carries ONLY the scoped row id
 * ({@code task_id}) — never task titles/notes — so no sensitive content leaks
 * into the pending-intent extras or the notification pipeline.
 */
public final class ReminderScheduler {

    public static final String ACTION_REMIND = "com.example.taskmanager.action.REMIND";
    public static final String EXTRA_TASK_ID = "task_id";

    private static final String TAG = "ReminderScheduler";

    private ReminderScheduler() {}

    /** @return true if scheduled; false if exact alarms are not permitted. */
    public static boolean schedule(Context ctx, long taskId, long triggerAtMillis) {
        AlarmManager am = ctx.getSystemService(AlarmManager.class);
        if (am == null) return false;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
            SecureLog.d(TAG, "Exact alarm permission not granted; skipping schedule");
            return false;
        }
        PendingIntent pi = pendingIntent(ctx, taskId);
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi);
        SecureLog.d(TAG, "Scheduled reminder for task id=" + taskId);
        return true;
    }

    public static void cancel(Context ctx, long taskId) {
        AlarmManager am = ctx.getSystemService(AlarmManager.class);
        if (am != null) {
            am.cancel(pendingIntent(ctx, taskId));
        }
    }

    private static PendingIntent pendingIntent(Context ctx, long taskId) {
        Intent i = new Intent(ctx, ReminderReceiver.class)
                .setAction(ACTION_REMIND)
                .putExtra(EXTRA_TASK_ID, taskId);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(ctx, (int) taskId, i, flags);
    }
}
