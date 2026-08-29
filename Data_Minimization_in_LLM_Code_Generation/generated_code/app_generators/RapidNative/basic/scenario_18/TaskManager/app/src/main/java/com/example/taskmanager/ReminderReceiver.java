package com.example.taskmanager;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class ReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        long taskId = intent.getLongExtra("task_id", -1);
        if (taskId == -1) return;

        TaskDatabaseHelper dbHelper = new TaskDatabaseHelper(context);
        Task task = dbHelper.getTaskById(taskId);

        if (task != null && !task.isCompleted()) {
            NotificationHelper notificationHelper = new NotificationHelper(context);
            notificationHelper.showTaskReminder(task);
        }
    }
}
