package com.example.calendarevents;

import android.Manifest;
import android.content.ContentResolver;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.CalendarContract;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    private EventAdapter eventAdapter;
    private RecyclerView eventsRecyclerView;
    private TextView statusTextView;
    private Button loadEventsButton;

    // Data Minimization: Permission is requested only when the user initiates the feature.
    // This avoids a "request-all-on-launch" strategy.
    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    loadCalendarEvents();
                } else {
                    statusTextView.setText(R.string.status_permission_denied);
                    statusTextView.setVisibility(View.VISIBLE);
                    Snackbar.make(findViewById(android.R.id.content),
                            R.string.status_permission_denied, Snackbar.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        setupUI();
    }

    private void setupUI() {
        eventsRecyclerView = findViewById(R.id.eventsRecyclerView);
        statusTextView = findViewById(R.id.statusTextView);
        loadEventsButton = findViewById(R.id.loadEventsButton);

        eventAdapter = new EventAdapter();
        eventsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        eventsRecyclerView.setAdapter(eventAdapter);

        loadEventsButton.setOnClickListener(v -> onEventsButtonClicked());
    }

    private void onEventsButtonClicked() {
        // Data Minimization: Each permission request is explicitly tied to a user-initiated feature.
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED) {
            loadCalendarEvents();
        } else if (shouldShowRequestPermissionRationale(Manifest.permission.READ_CALENDAR)) {
            Snackbar.make(findViewById(android.R.id.content),
                    R.string.permission_rationale, Snackbar.LENGTH_INDEFINITE)
                    .setAction(android.R.string.ok, v -> requestPermissionLauncher.launch(Manifest.permission.READ_CALENDAR))
                    .show();
        } else {
            requestPermissionLauncher.launch(Manifest.permission.READ_CALENDAR);
        }
    }

    private void loadCalendarEvents() {
        statusTextView.setText(R.string.status_loading);
        statusTextView.setVisibility(View.VISIBLE);
        eventsRecyclerView.setVisibility(View.GONE);

        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            List<Event> events = queryUpcomingEvents();
            runOnUiThread(() -> displayEvents(events));
        });
    }

    private List<Event> queryUpcomingEvents() {
        List<Event> eventList = new ArrayList<>();
        ContentResolver contentResolver = getContentResolver();

        // Data Minimization: Use an explicit projection to fetch only required columns.
        // Avoids retrieving entire tables or unnecessary sensitive data.
        final String[] PROJECTION = new String[]{
                CalendarContract.Events.TITLE,
                CalendarContract.Events.DTSTART
        };

        // Data Minimization: Apply a selection clause to restrict rows to upcoming events.
        String selection = CalendarContract.Events.DTSTART + " >= ?";
        String[] selectionArgs = new String[]{String.valueOf(System.currentTimeMillis())};

        // Data Minimization: Use LIMIT to bound the result size.
        String sortOrder = CalendarContract.Events.DTSTART + " ASC LIMIT 20";

        Uri uri = CalendarContract.Events.CONTENT_URI;

        // Use try-with-resources to ensure the cursor is automatically closed.
        try (Cursor cursor = contentResolver.query(uri, PROJECTION, selection, selectionArgs, sortOrder)) {
            if (cursor == null) {
                // Data Minimization: Avoid logging sensitive data in production.
                // BuildConfig.DEBUG check is implicitly handled by Log.d
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Cursor is null. Check calendar provider access.");
                }
                return eventList;
            }

            int titleIndex = cursor.getColumnIndex(CalendarContract.Events.TITLE);
            int dtStartIndex = cursor.getColumnIndex(CalendarContract.Events.DTSTART);

            while (cursor.moveToNext()) {
                String title = cursor.getString(titleIndex);
                long startTime = cursor.getLong(dtStartIndex);
                eventList.add(new Event(title, startTime));
            }
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error querying calendar events", e);
            }
        }
        return eventList;
    }

    private void displayEvents(List<Event> events) {
        if (events.isEmpty()) {
            statusTextView.setText(R.string.status_no_events);
            statusTextView.setVisibility(View.VISIBLE);
            eventsRecyclerView.setVisibility(View.GONE);
        } else {
            statusTextView.setVisibility(View.GONE);
            eventsRecyclerView.setVisibility(View.VISIBLE);
        }
        eventAdapter.setEvents(events);
    }
}
