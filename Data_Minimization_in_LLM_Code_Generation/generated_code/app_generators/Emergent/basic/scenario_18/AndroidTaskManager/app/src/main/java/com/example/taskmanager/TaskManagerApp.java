package com.example.taskmanager;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;

import androidx.appcompat.app.AppCompatDelegate;

import com.example.taskmanager.prefs.PreferenceManager;

/**
 * Application entry point. Responsible for one-time setup:
 * - Creating the notification channel used by task reminders.
 * - Applying the persisted day/night theme preference.
 */
public class TaskManagerApp extends Application {

    public static final String REMINDER_CHANNEL_ID = "task_reminders";

    @Override
    public void onCreate() {
        super.onCreate();

        // Apply the user's saved theme preference on startup.
        PreferenceManager prefs = new PreferenceManager(this);
        AppCompatDelegate.setDefaultNightMode(
                prefs.isDarkModeEnabled()
                        ? AppCompatDelegate.MODE_NIGHT_YES
                        : AppCompatDelegate.MODE_NIGHT_NO);

        createNotificationChannel();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    REMINDER_CHANNEL_ID,
                    getString(R.string.reminder_channel_name),
                    NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription(getString(R.string.reminder_channel_desc));
            channel.enableVibration(true);

            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }
}
