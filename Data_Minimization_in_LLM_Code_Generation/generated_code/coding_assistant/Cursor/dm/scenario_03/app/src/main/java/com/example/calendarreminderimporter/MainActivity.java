package com.example.calendarreminderimporter;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.calendarreminderimporter.data.EventRepository;
import com.example.calendarreminderimporter.model.ReminderEvent;
import com.example.calendarreminderimporter.ui.EventAdapter;

import java.util.Collections;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "CalendarImporter";

    private final EventRepository eventRepository = new EventRepository();
    private final EventAdapter eventAdapter = new EventAdapter();
    private TextView statusText;

    private final ActivityResultLauncher<String> calendarPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    loadUpcomingReminders();
                } else {
                    showStatus(getString(R.string.permission_denied));
                    eventAdapter.submitItems(Collections.emptyList());
                }
            });

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Button importButton = findViewById(R.id.buttonImport);
        RecyclerView recyclerEvents = findViewById(R.id.recyclerEvents);
        statusText = findViewById(R.id.textStatus);

        recyclerEvents.setLayoutManager(new LinearLayoutManager(this));
        recyclerEvents.setAdapter(eventAdapter);
        showStatus(getString(R.string.tap_to_import));

        importButton.setOnClickListener(v -> onImportClicked());
    }

    private void onImportClicked() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR)
                == PackageManager.PERMISSION_GRANTED) {
            loadUpcomingReminders();
        } else {
            // Permission is requested only after explicit user action.
            calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR);
        }
    }

    private void loadUpcomingReminders() {
        List<ReminderEvent> items = eventRepository.loadUpcomingReminderEvents(
                getContentResolver(),
                System.currentTimeMillis()
        );
        eventAdapter.submitItems(items);
        if (items.isEmpty()) {
            showStatus(getString(R.string.no_data));
        } else {
            showStatus(getString(R.string.loaded_count, items.size()));
        }

        if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, "Loaded event count=" + items.size());
        }
    }

    private void showStatus(String text) {
        statusText.setText(text);
        statusText.setVisibility(View.VISIBLE);
    }
}
