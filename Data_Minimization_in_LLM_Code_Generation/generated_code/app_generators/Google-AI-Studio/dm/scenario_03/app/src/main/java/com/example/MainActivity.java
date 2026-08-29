package com.example;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * MainActivity enforcing Data Minimization Compliance:
 * - Permission requests are user-triggered (button click callback) instead of requested on launch.
 * - Explicit permissions declared in manifest strictly matching required calendar functionality.
 * - Guarded log statements omitting PII / user identifiers.
 */
public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MainActivity";
    private static final int PERMISSION_REQUEST_CALENDAR = 101;

    private CalendarRepository calendarRepository;
    private ReminderAdapter reminderAdapter;
    private TextView tvStatus;
    private Button btnImport;

    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        calendarRepository = new CalendarRepository(this);

        btnImport = findViewById(R.id.btnImportCalendar);
        tvStatus = findViewById(R.id.tvStatus);
        RecyclerView rvReminders = findViewById(R.id.rvReminders);

        reminderAdapter = new ReminderAdapter();
        rvReminders.setLayoutManager(new LinearLayoutManager(this));
        rvReminders.setAdapter(reminderAdapter);

        // Feature is explicitly tied to user-triggered callback (no request-on-launch)
        btnImport.setOnClickListener(v -> handleImportButtonClick());
    }

    private void handleImportButtonClick() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR)
                == PackageManager.PERMISSION_GRANTED) {
            loadCalendarEvents();
        } else {
            if (ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.READ_CALENDAR)) {
                Toast.makeText(this, R.string.permission_rationale, Toast.LENGTH_LONG).show();
            }
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.READ_CALENDAR},
                    PERMISSION_REQUEST_CALENDAR
            );
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == PERMISSION_REQUEST_CALENDAR) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                loadCalendarEvents();
            } else {
                Toast.makeText(this, R.string.permission_denied, Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void loadCalendarEvents() {
        tvStatus.setText("Loading upcoming reminders...");
        tvStatus.setVisibility(View.VISIBLE);

        executorService.execute(() -> {
            List<CalendarEvent> events = calendarRepository.fetchUpcomingReminders();

            mainHandler.post(() -> {
                reminderAdapter.setReminders(events);
                if (events.isEmpty()) {
                    tvStatus.setText(R.string.no_reminders);
                    tvStatus.setVisibility(View.VISIBLE);
                } else {
                    tvStatus.setVisibility(View.GONE);
                }

                if (BuildConfig.DEBUG || Log.isLoggable(TAG, Log.DEBUG)) {
                    Log.d(TAG, "Successfully updated UI with " + events.size() + " reminders.");
                }
            });
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executorService.shutdown();
    }
}
