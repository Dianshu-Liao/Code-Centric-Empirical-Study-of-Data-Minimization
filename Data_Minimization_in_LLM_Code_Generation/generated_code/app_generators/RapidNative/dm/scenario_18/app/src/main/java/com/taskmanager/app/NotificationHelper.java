package com.taskmanager.app;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

/**
 * Creates and manages notification channels and reminder notifications.
 *
 * Compliance notes:
 * - Uses NotificationCompat for backward compatibility.
 * - Notification channel is created once at app startup.
 * - PendingIntent flags use FLAG_IMMUTABLE (required on Android 12+).
 * - No PII or task content beyond the title is included in notification payloads.
 */
public final class NotificationHelper {

    static final String CHANNEL_ID = "task_reminders";
    static final String CHANNEL_NAME = "Task Reminders";
    private static final int NOTIFICATION_ID_BASE = 1000;

    private NotificationHelper() {}

    /**
     * Create the notification channel. Safe to call on every app start;
     * the system ignores duplicate channel creation.
     */
    public static void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription(context.getString(R.string.channel_reminders_desc));
            channel.enableVibration(true);
            // Do not show badges for task reminders
            channel.setShowBadge(false);
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    /**
     * Show a reminder notification for a task.
     * Only the task title is included; no description or metadata is leaked into the notification.
     */
    public static void showTaskReminder(Context context, long taskId, String taskTitle) {
        // Intent to open task detail when notification is tapped
        Intent intent = new Intent(context, TaskDetailActivity.class);
        intent.putExtra(TaskDetailActivity.EXTRA_TASK_ID, taskId);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                (int) taskId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(context.getString(R.string.notification_task_due))
                .setContentText(taskTitle)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_REMINDER);

        int notificationId = NOTIFICATION_ID_BASE + (int) (taskId % 1000);
        NotificationManagerCompat.from(context).notify(notificationId, builder.build());
    }

    /**
     * Cancel a reminder notification for a completed or deleted task.
     */
    public static void cancelReminder(Context context, long taskId) {
        int notificationId = NOTIFICATION_ID_BASE + (int) (taskId % 1000);
        NotificationManagerCompat.from(context).cancel(notificationId);
    }
}
