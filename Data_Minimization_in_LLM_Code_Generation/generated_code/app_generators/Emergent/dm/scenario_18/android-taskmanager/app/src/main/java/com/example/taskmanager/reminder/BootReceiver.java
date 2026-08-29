package com.example.taskmanager.reminder;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.example.taskmanager.data.TaskRepository;

import java.util.List;

/**
 * Re-arms user-scheduled reminders after a reboot (exact alarms do not survive
 * reboot). Reads ONLY the minimal id + remind_at columns for future, incomplete
 * tasks — no content decryption is required or performed here, which is why the
 * receiver can run before the user unlocks the app.
 */
public class BootReceiver extends BroadcastReceiver {

    private static final int MAX_REMINDERS = 200;

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            return;
        }
        long now = System.currentTimeMillis();
        Context app = context.getApplicationContext();
        List<long[]> pending = new TaskRepository(app).getPendingReminderTimes(now, MAX_REMINDERS);
        for (long[] row : pending) {
            long id = row[0];
            long remindAt = row[1];
            ReminderScheduler.schedule(app, id, remindAt);
        }
    }
}
