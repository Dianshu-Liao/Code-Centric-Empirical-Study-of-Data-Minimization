package com.example.taskmanager.reminder;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import androidx.activity.result.ActivityResultLauncher;
import androidx.core.content.ContextCompat;

/**
 * Centralizes the two runtime capabilities the reminder feature needs. Every
 * method here is intended to be invoked from a user-initiated callback (a
 * switch toggle or a Save tap) — never from a launcher/lifecycle context — in
 * line with the "no request-all-on-launch" policy.
 */
public final class PermissionHelper {

    private PermissionHelper() {}

    // ---- POST_NOTIFICATIONS (Android 13+) ----------------------------------

    public static boolean hasNotificationPermission(Context ctx) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return true; // Not a runtime permission before API 33.
        }
        return ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** Call ONLY from a user action (e.g. enabling the reminder switch). */
    public static void requestNotificationPermission(ActivityResultLauncher<String> launcher) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    // ---- SCHEDULE_EXACT_ALARM (Android 12+) --------------------------------

    public static boolean canScheduleExact(Context ctx) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return true;
        }
        AlarmManager am = ctx.getSystemService(AlarmManager.class);
        return am != null && am.canScheduleExactAlarms();
    }

    /**
     * Sends the user to the system "Alarms & reminders" special-access screen.
     * Invoked only after the user tries to save a task with an exact reminder.
     */
    public static void openExactAlarmSettings(Activity activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.parse("package:" + activity.getPackageName()));
            activity.startActivity(intent);
        }
    }
}
