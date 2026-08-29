package com.example.taskmanager.reminders;

import android.app.Notification;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.example.taskmanager.BuildConfig;
import com.example.taskmanager.MainActivity;
import com.example.taskmanager.R;
import com.example.taskmanager.utils.NotificationUtils;

public class ReminderBroadcastReceiver extends BroadcastReceiver {

    public static final String EXTRA_TASK_ID = "extra_task_id";
    public static final String EXTRA_TASK_TITLE = "extra_task_title";
    private static final String TAG = "ReminderReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        long taskId = intent.getLongExtra(EXTRA_TASK_ID, -1);
        String taskTitle = intent.getStringExtra(EXTRA_TASK_TITLE);

        if (taskId == -1 || taskTitle == null) {
            // Guideline: Avoid logging raw user input. Log generic error instead.
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Received invalid task data in reminder broadcast.");
            }
            return;
        }

        // Create an intent to open the app when the notification is tapped
        Intent contentIntent = new Intent(context, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                (int) taskId,
                contentIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Notification notification = new NotificationCompat.Builder(context, NotificationUtils.REMINDER_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground) // Replace with a proper icon
                .setContentTitle("Task Reminder")
                .setContentText(taskTitle)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build();

        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
        try {
            // The POST_NOTIFICATIONS permission was already checked when the alarm was set.
            notificationManager.notify((int) taskId, notification);
        } catch (SecurityException e) {
            // Guideline: Guard log statements.
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to show notification due to SecurityException. " +
                        "Is POST_NOTIFICATIONS permission granted?", e);
            }
        }
    }
}
