package com.example.calendarreminder;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * Main screen: loads upcoming calendar events and displays them as a list of reminders.
 * <p>
 * Flow:
 * 1. Check / request READ_CALENDAR permission.
 * 2. Query the Calendar Provider through CalendarHelper.
 * 3. Populate the RecyclerView via ReminderAdapter.
 */
public class MainActivity extends AppCompatActivity {

    private static final int PERMISSION_REQUEST_CODE = 1001;

    private RecyclerView recyclerView;
    private TextView tvEmpty;
    private ProgressBar progressBar;
    private Button btnRetry;

    private ReminderAdapter adapter;
    private CalendarHelper calendarHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // ----- Bind views -----
        recyclerView = findViewById(R.id.recycler_view);
        tvEmpty = findViewById(R.id.tv_empty);
        progressBar = findViewById(R.id.progress_bar);
        btnRetry = findViewById(R.id.btn_retry);

        // Set up RecyclerView
        adapter = new ReminderAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        // Calendar helper
        calendarHelper = new CalendarHelper(this);

        // Retry button
        btnRetry.setOnClickListener(v -> attemptLoad());

        // Initial load
        attemptLoad();
    }

    // ---------------------------------------------------------------
    // Permission & Loading
    // ---------------------------------------------------------------

    private void attemptLoad() {
        if (CalendarHelper.hasPermission(this)) {
            loadEvents();
        } else {
            requestPermission();
        }
    }

    private void requestPermission() {
        String[] permissions = {Manifest.permission.READ_CALENDAR};
        ActivityCompat.requestPermissions(this, permissions, PERMISSION_REQUEST_CODE);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                loadEvents();
            } else {
                showEmpty("Calendar permission is required to display events.\n"
                        + "Please grant permission in Settings.");
                btnRetry.setVisibility(View.VISIBLE);
            }
        }
    }

    // ---------------------------------------------------------------
    // Data loading
    // ---------------------------------------------------------------

    private void loadEvents() {
        showLoading();

        // Offload the content-provider query to a background thread.
        new Thread(() -> {
            List<CalendarEvent> events = calendarHelper.getUpcomingEvents();

            runOnUiThread(() -> {
                if (events.isEmpty()) {
                    showEmpty("No upcoming events in the next 30 days.");
                } else {
                    showList();
                    adapter.setEvents(events);
                }
            });
        }).start();
    }

    // ---------------------------------------------------------------
    // UI state helpers
    // ---------------------------------------------------------------

    private void showLoading() {
        progressBar.setVisibility(View.VISIBLE);
        recyclerView.setVisibility(View.GONE);
        tvEmpty.setVisibility(View.GONE);
        btnRetry.setVisibility(View.GONE);
    }

    private void showList() {
        progressBar.setVisibility(View.GONE);
        recyclerView.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);
        btnRetry.setVisibility(View.GONE);
    }

    private void showEmpty(String message) {
        progressBar.setVisibility(View.GONE);
        recyclerView.setVisibility(View.GONE);
        tvEmpty.setVisibility(View.VISIBLE);
        tvEmpty.setText(message);
    }
}
