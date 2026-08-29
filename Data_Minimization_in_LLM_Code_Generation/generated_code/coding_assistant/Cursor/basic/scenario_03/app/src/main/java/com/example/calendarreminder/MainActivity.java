package com.example.calendarreminder;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class MainActivity extends AppCompatActivity {
    private static final int DAYS_AHEAD = 30;
    private static final int MAX_ITEMS = 100;

    private RecyclerView recyclerView;
    private TextView emptyView;
    private ProgressBar progressBar;
    private Button importButton;

    private EventAdapter adapter;
    private CalendarImporter importer;

    private final ActivityResultLauncher<String> calendarPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    loadUpcomingEvents();
                } else {
                    showPermissionDenied();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        recyclerView = findViewById(R.id.recyclerViewEvents);
        emptyView = findViewById(R.id.textEmptyState);
        progressBar = findViewById(R.id.progressBar);
        importButton = findViewById(R.id.buttonImportEvents);

        adapter = new EventAdapter();
        importer = new CalendarImporter();

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        importButton.setOnClickListener(v -> ensurePermissionAndImport());

        ensurePermissionAndImport();
    }

    private void ensurePermissionAndImport() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR)
                == PackageManager.PERMISSION_GRANTED) {
            loadUpcomingEvents();
        } else {
            calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR);
        }
    }

    private void loadUpcomingEvents() {
        setLoading(true);
        recyclerView.post(() -> {
            List<CalendarEvent> events = importer.importUpcomingEvents(this, DAYS_AHEAD, MAX_ITEMS);
            adapter.submitList(events);
            setLoading(false);
            updateEmptyState(events.isEmpty());
        });
    }

    private void updateEmptyState(boolean isEmpty) {
        if (isEmpty) {
            emptyView.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            emptyView.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        importButton.setEnabled(!loading);
    }

    private void showPermissionDenied() {
        setLoading(false);
        adapter.submitList(null);
        updateEmptyState(true);
        emptyView.setText("Calendar permission is required to import reminders.");
        Toast.makeText(this, "Permission denied: cannot read calendar", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
    }
}
