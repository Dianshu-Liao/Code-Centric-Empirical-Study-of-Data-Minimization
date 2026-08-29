package com.example.taskmanager.reminders;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.example.taskmanager.data.TaskRepository;
import com.example.taskmanager.prefs.Prefs;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (!Prefs.notificationsEnabled(context)) return;
        TaskRepository repo = new TaskRepository(context);
        ReminderScheduler.rescheduleAll(context, repo.listWithFutureReminders());
    }
}
