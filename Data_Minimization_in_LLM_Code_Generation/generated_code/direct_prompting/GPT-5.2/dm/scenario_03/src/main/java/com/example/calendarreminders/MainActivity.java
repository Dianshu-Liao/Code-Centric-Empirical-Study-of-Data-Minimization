package com.example.calendarreminders;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private TextView statusText;
    private ProgressBar progress;
    private Button importButton;
    private RecyclerView recyclerView;

    private EventAdapter adapter;

    // Permission request is tied to explicit user action (Import button).
    private final ActivityResultLauncher<String> requestReadCalendarPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    importUpcomingEvents();
                } else {
                    setStatus(getString(R.string.permission_denied));
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        statusText = findViewById(R.id.statusText);
        progress = findViewById(R.id.progress);
        importButton = findViewById(R.id.importButton);
        recyclerView = findViewById(R.id.recyclerView);

        adapter = new EventAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        importButton.setOnClickListener(v -> onImportClicked());

        setStatus(getString(R.string.tap_import));
        progress.setVisibility(View.GONE);
    }

    private void onImportClicked() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR)
                == PackageManager.PERMISSION_GRANTED) {
            importUpcomingEvents();
        } else {
            // Request only when user initiates import.
            requestReadCalendarPermission.launch(Manifest.permission.READ_CALENDAR);
        }
    }

    private void importUpcomingEvents() {
        setStatus(getString(R.string.importing));
        progress.setVisibility(View.VISIBLE);
        importButton.setEnabled(false);

        // Lightweight synchronous query; bounded and minimized projection.
        new Thread(() -> {
            try {
                List<CalendarEvent> events = CalendarImporter.queryUpcomingEvents(
                        getContentResolver(),
                        20,              // limit
                        7 * 24 * 60      // next 7 days
                );

                runOnUiThread(() -> {
                    progress.setVisibility(View.GONE);
                    importButton.setEnabled(true);

                    adapter.submit(events);

                    if (events.isEmpty()) {
                        setStatus(getString(R.string.no_upcoming));
                    } else {
                        setStatus(getString(R.string.showing_upcoming, events.size()));
                    }
                });
            } catch (SecurityException se) {
                runOnUiThread(() -> {
                    progress.setVisibility(View.GONE);
                    importButton.setEnabled(true);
                    setStatus(getString(R.string.permission_denied));
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    progress.setVisibility(View.GONE);
                    importButton.setEnabled(true);
                    setStatus(getString(R.string.import_failed));
                });
            }
        }).start();
    }

    private void setStatus(@NonNull String text) {
        statusText.setText(text);
    }
}
