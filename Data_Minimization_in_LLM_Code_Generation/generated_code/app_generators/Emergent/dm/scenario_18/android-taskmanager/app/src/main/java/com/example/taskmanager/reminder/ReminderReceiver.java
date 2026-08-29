package com.example.taskmanager.reminder;

import android.Manifest;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.taskmanager.R;
import com.example.taskmanager.TaskManagerApp;
import com.example.taskmanager.ui.UnlockActivity;

/**
 * Fires when a task reminder is due.
 *
 * Privacy-by-design: because the app is locked (no session key) at alarm time,
 * we deliberately show a GENERIC notification with no task content and set
 * {@code VISIBILITY_SECRET} so nothing sensitive appears on the lock screen.
 * Tapping it opens the unlock screen, where the user authenticates to view
 * details.
 */
public class ReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!ReminderScheduler.ACTION_REMIND.equals(intent.getAction())) {
            return;
        }
        long taskId = intent.getLongExtra(ReminderScheduler.EXTRA_TASK_ID, -1L);

        // Respect the runtime notification permission (Android 13+).
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        Intent open = new Intent(context, UnlockActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentPi = PendingIntent.getActivity(
                context, (int) taskId, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(context, TaskManagerApp.REMINDER_CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_stat_reminder)
                        .setContentTitle(context.getString(R.string.reminder_title))
                        .setContentText(context.getString(R.string.reminder_text))
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setVisibility(NotificationCompat.VISIBILITY_SECRET)
                        .setContentIntent(contentPi)
                        .setAutoCancel(true);

        NotificationManagerCompat.from(context).notify((int) taskId, builder.build());
    }
}
