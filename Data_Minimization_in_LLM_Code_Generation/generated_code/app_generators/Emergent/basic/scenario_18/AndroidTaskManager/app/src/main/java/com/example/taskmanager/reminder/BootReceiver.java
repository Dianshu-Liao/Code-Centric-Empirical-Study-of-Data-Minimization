package com.example.taskmanager.reminder;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.example.taskmanager.db.TaskDao;
import com.example.taskmanager.model.Task;

import java.util.List;

/**
 * Re-schedules all pending reminders after the device reboots, since alarms
 * are cleared on shutdown.
 */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            return;
        }

        TaskDao dao = new TaskDao(context);
        List<Task> tasks = dao.getTasksWithActiveReminders();
        for (Task task : tasks) {
            ReminderScheduler.schedule(context, task);
        }
    }
}
