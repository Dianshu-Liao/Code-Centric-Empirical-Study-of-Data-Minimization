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

    private RecyclerView recyclerView;
    private TextView statusText;
    private ProgressBar progressBar;
    private Button refreshButton;

    private EventAdapter adapter;

    private final ActivityResultLauncher<String> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    loadEvents();
                } else {
                    showStatus("Permission denied. Grant Calendar permission to import events.");
                    adapter.submitList(java.util.Collections.emptyList());
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        recyclerView = findViewById(R.id.recyclerView);
        statusText = findViewById(R.id.statusText);
        progressBar = findViewById(R.id.progressBar);
        refreshButton = findViewById(R.id.refreshButton);

        adapter = new EventAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        refreshButton.setOnClickListener(v -> ensurePermissionAndLoad());

        ensurePermissionAndLoad();
    }

    private void ensurePermissionAndLoad() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR)
                == PackageManager.PERMISSION_GRANTED) {
            loadEvents();
        } else {
            showStatus("Requesting Calendar permission…");
            permissionLauncher.launch(Manifest.permission.READ_CALENDAR);
        }
    }

    private void loadEvents() {
        showLoading(true);
        showStatus("Importing upcoming events…");

        new Thread(() -> {
            try {
                List<CalendarEvent> events = CalendarRepository.queryUpcomingEvents(
                        this,
                        50,
                        14 // next 14 days
                );

                runOnUiThread(() -> {
                    showLoading(false);
                    adapter.submitList(events);
                    if (events.isEmpty()) {
                        showStatus("No upcoming events found.");
                    } else {
                        showStatus("Upcoming reminders: " + events.size());
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    showLoading(false);
                    showStatus("Failed to import events: " + e.getMessage());
                    adapter.submitList(java.util.Collections.emptyList());
                });
            }
        }).start();
    }

    private void showLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        refreshButton.setEnabled(!loading);
    }

    private void showStatus(@NonNull String text) {
        statusText.setText(text);
    }
}
