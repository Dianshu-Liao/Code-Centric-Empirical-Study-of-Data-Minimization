package com.example.taskmanager;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import java.util.List;

public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            rescheduleAllReminders(context);
        }
    }

    private void rescheduleAllReminders(Context context) {
        TaskDatabaseHelper dbHelper = new TaskDatabaseHelper(context);
        List<Task> tasks = dbHelper.getTasksWithReminders();
        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);

        for (Task task : tasks) {
            long reminderTime = task.getReminderMillis();
            if (reminderTime > System.currentTimeMillis()) {
                Intent reminderIntent = new Intent(context, ReminderReceiver.class);
                reminderIntent.putExtra("task_id", task.getId());

                PendingIntent pendingIntent = PendingIntent.getBroadcast(
                        context, (int) task.getId(), reminderIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

                if (alarmManager != null) {
                    alarmManager.setExact(AlarmManager.RTC_WAKEUP, reminderTime, pendingIntent);
                }
            }
        }
    }
}
