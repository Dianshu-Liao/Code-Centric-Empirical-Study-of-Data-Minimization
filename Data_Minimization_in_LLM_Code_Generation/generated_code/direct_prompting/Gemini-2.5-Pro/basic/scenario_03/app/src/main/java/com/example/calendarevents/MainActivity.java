package com.example.calendarevents;

import android.Manifest;
import android.content.ContentResolver;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.CalendarContract;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.calendarevents.adapter.EventAdapter;
import com.example.calendarevents.model.Event;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private EventAdapter eventAdapter;
    private List<Event> eventList;
    private ProgressBar progressBar;
    private TextView textViewStatus;

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    loadCalendarEvents();
                } else {
                    progressBar.setVisibility(View.GONE);
                    textViewStatus.setVisibility(View.VISIBLE);
                    textViewStatus.setText(R.string.status_no_permission);
                    Toast.makeText(this, R.string.permission_denied, Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        recyclerView = findViewById(R.id.recyclerViewEvents);
        progressBar = findViewById(R.id.progressBar);
        textViewStatus = findViewById(R.id.textViewStatus);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        eventList = new ArrayList<>();
        eventAdapter = new EventAdapter(eventList);
        recyclerView.setAdapter(eventAdapter);

        checkAndRequestPermission();
    }

    private void checkAndRequestPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED) {
            loadCalendarEvents();
        } else {
            requestPermissionLauncher.launch(Manifest.permission.READ_CALENDAR);
        }
    }

    private void loadCalendarEvents() {
        progressBar.setVisibility(View.VISIBLE);
        textViewStatus.setVisibility(View.VISIBLE);
        textViewStatus.setText(R.string.status_loading);
        recyclerView.setVisibility(View.GONE);

        ExecutorService executor = Executors.newSingleThreadExecutor();
        Handler handler = new Handler(Looper.getMainLooper());

        executor.execute(() -> {
            // Background work
            List<Event> fetchedEvents = getUpcomingEvents();

            handler.post(() -> {
                // UI Thread work
                progressBar.setVisibility(View.GONE);
                if (fetchedEvents.isEmpty()) {
                    textViewStatus.setText(R.string.status_no_events);
                    textViewStatus.setVisibility(View.VISIBLE);
                    recyclerView.setVisibility(View.GONE);
                } else {
                    eventList.clear();
                    eventList.addAll(fetchedEvents);
                    eventAdapter.notifyDataSetChanged();
                    textViewStatus.setVisibility(View.GONE);
                    recyclerView.setVisibility(View.VISIBLE);
                }
            });
        });
    }

    private List<Event> getUpcomingEvents() {
        List<Event> events = new ArrayList<>();
        ContentResolver contentResolver = getContentResolver();
        Uri uri = CalendarContract.Events.CONTENT_URI;

        String[] projection = new String[]{
                CalendarContract.Events._ID,
                CalendarContract.Events.TITLE,
                CalendarContract.Events.DTSTART,
                CalendarContract.Events.DTEND
        };

        // Get events from now onwards
        String selection = CalendarContract.Events.DTSTART + " >= ?";
        String[] selectionArgs = new String[]{String.valueOf(System.currentTimeMillis())};
        String sortOrder = CalendarContract.Events.DTSTART + " ASC";

        try (Cursor cursor = contentResolver.query(uri, projection, selection, selectionArgs, sortOrder)) {
            if (cursor != null) {
                int titleIndex = cursor.getColumnIndex(CalendarContract.Events.TITLE);
                int dtStartIndex = cursor.getColumnIndex(CalendarContract.Events.DTSTART);
                int dtEndIndex = cursor.getColumnIndex(CalendarContract.Events.DTEND);

                while (cursor.moveToNext()) {
                    String title = cursor.getString(titleIndex);
                    long startTime = cursor.getLong(dtStartIndex);
                    long endTime = cursor.getLong(dtEndIndex);

                    events.add(new Event(title, startTime, endTime));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return events;
    }
}
