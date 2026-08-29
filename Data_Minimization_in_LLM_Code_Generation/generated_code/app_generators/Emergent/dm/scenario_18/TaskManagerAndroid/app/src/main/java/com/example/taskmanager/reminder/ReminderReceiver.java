package com.example.taskmanager.reminder;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import com.example.taskmanager.R;

/**
 * Receives the reboot broadcast (to reschedule reminders) and the exact-alarm
 * fire broadcast (to show a local notification). Everything stays on-device.
 */
public class ReminderReceiver extends BroadcastReceiver {

    public static final String CHANNEL_ID = "task_reminders";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)) {
            RebootRescheduler.rescheduleAll(context);
            return;
        }
        if (ReminderScheduler.ACTION_FIRE.equals(action)) {
            long id = intent.getLongExtra(ReminderScheduler.EXTRA_TASK_ID, -1);
            String title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE);
            if (title == null) {
                title = context.getString(R.string.reminder_default);
            }
            showNotification(context, id, title);
        }
    }

    private void showNotification(Context context, long id, String title) {
        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.reminder_channel),
                    NotificationManager.IMPORTANCE_HIGH);
            manager.createNotificationChannel(channel);
        }
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(context.getString(R.string.reminder_title))
                .setContentText(title)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH);
        manager.notify((int) id, builder.build());
    }
}
