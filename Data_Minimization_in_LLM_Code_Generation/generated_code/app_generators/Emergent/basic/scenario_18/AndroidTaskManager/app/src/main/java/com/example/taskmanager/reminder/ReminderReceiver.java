package com.example.taskmanager.reminder;

import android.Manifest;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.example.taskmanager.MainActivity;
import com.example.taskmanager.R;
import com.example.taskmanager.TaskManagerApp;
import com.example.taskmanager.prefs.PreferenceManager;

/**
 * Receives scheduled alarms and posts a notification for the due task.
 */
public class ReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        // Respect the user's notification preference.
        PreferenceManager prefs = new PreferenceManager(context);
        if (!prefs.areNotificationsEnabled()) {
            return;
        }

        long taskId = intent.getLongExtra(ReminderScheduler.EXTRA_TASK_ID, 0);
        String title = intent.getStringExtra(ReminderScheduler.EXTRA_TASK_TITLE);
        String desc = intent.getStringExtra(ReminderScheduler.EXTRA_TASK_DESC);

        if (title == null || title.isEmpty()) {
            title = context.getString(R.string.reminder_default_title);
        }

        Intent openIntent = new Intent(context, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent contentIntent = PendingIntent.getActivity(
                context, (int) taskId, openIntent, flags);

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(context, TaskManagerApp.REMINDER_CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_notification)
                        .setContentTitle(context.getString(R.string.reminder_notification_title))
                        .setContentText(title)
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setCategory(NotificationCompat.CATEGORY_REMINDER)
                        .setAutoCancel(true)
                        .setContentIntent(contentIntent);

        if (desc != null && !desc.isEmpty()) {
            builder.setStyle(new NotificationCompat.BigTextStyle().bigText(desc));
        }

        // On Android 13+ POST_NOTIFICATIONS must be granted before posting.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        NotificationManagerCompat.from(context).notify((int) taskId, builder.build());
    }
}
