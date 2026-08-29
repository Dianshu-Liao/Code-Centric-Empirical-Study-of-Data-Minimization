package com.example.taskmanager;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;

import androidx.appcompat.app.AppCompatDelegate;

import com.example.taskmanager.prefs.AppPreferences;

/**
 * Application entry point.
 *
 * Note: NO permission request, network call, or biometric prompt is issued
 * here. Creating a notification channel does not require a permission and does
 * not collect data. This keeps the launch path free of any implicit
 * "request-all-on-launch" behaviour.
 */
public class TaskManagerApp extends Application {

    public static final String REMINDER_CHANNEL_ID = "task_reminders";

    @Override
    public void onCreate() {
        super.onCreate();

        AppCompatDelegate.setDefaultNightMode(
                AppPreferences.isDarkTheme(this)
                        ? AppCompatDelegate.MODE_NIGHT_YES
                        : AppCompatDelegate.MODE_NIGHT_NO);

        createReminderChannel();
    }

    private void createReminderChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    REMINDER_CHANNEL_ID,
                    getString(R.string.reminder_channel_name),
                    NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription(getString(R.string.reminder_channel_desc));
            channel.setLockscreenVisibility(android.app.Notification.VISIBILITY_SECRET);
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) {
                nm.createNotificationChannel(channel);
            }
        }
    }
}
