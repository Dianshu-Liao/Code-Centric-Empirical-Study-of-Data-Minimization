package com.example.calendarreminders;

import android.Manifest;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import java.util.List;

/**
 * Entry point of the app. Handles the READ_CALENDAR runtime permission,
 * imports upcoming events from the device calendar and displays them as
 * a list of reminders.
 */
public class MainActivity extends AppCompatActivity {

    private static final int REQUEST_READ_CALENDAR = 1001;

    private RecyclerView recyclerView;
    private EventAdapter adapter;
    private SwipeRefreshLayout swipeRefresh;
    private View emptyState;
    private TextView emptyTitle;
    private TextView emptyMessage;
    private Button emptyButton;

    private CalendarRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repository = new CalendarRepository(this);

        recyclerView = findViewById(R.id.event_list);
        swipeRefresh = findViewById(R.id.swipe_refresh);
        emptyState = findViewById(R.id.empty_state);
        emptyTitle = findViewById(R.id.empty_title);
        emptyMessage = findViewById(R.id.empty_message);
        emptyButton = findViewById(R.id.empty_button);

        adapter = new EventAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        swipeRefresh.setOnRefreshListener(this::loadOrRequest);

        loadOrRequest();
    }

    private void loadOrRequest() {
        if (hasCalendarPermission()) {
            loadEvents();
        } else {
            swipeRefresh.setRefreshing(false);
            if (ActivityCompat.shouldShowRequestPermissionRationale(
                    this, Manifest.permission.READ_CALENDAR)) {
                showRationaleEmptyState();
            } else {
                requestCalendarPermission();
            }
        }
    }

    private boolean hasCalendarPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestCalendarPermission() {
        ActivityCompat.requestPermissions(
                this,
                new String[]{Manifest.permission.READ_CALENDAR},
                REQUEST_READ_CALENDAR);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_READ_CALENDAR) {
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                loadEvents();
            } else {
                boolean canAskAgain = ActivityCompat.shouldShowRequestPermissionRationale(
                        this, Manifest.permission.READ_CALENDAR);
                if (canAskAgain) {
                    showRationaleEmptyState();
                } else {
                    showBlockedEmptyState();
                }
            }
        }
    }

    private void loadEvents() {
        swipeRefresh.setRefreshing(true);
        new LoadEventsTask().execute();
    }

    private void showEvents(List<CalendarEvent> events) {
        swipeRefresh.setRefreshing(false);
        if (events == null || events.isEmpty()) {
            showNoEventsEmptyState();
        } else {
            emptyState.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
            adapter.setEvents(events);
        }
    }

    // ---- Empty / permission states -------------------------------------

    private void showRationaleEmptyState() {
        recyclerView.setVisibility(View.GONE);
        emptyState.setVisibility(View.VISIBLE);
        emptyTitle.setText(R.string.permission_needed_title);
        emptyMessage.setText(R.string.permission_needed_message);
        emptyButton.setText(R.string.grant_permission);
        emptyButton.setVisibility(View.VISIBLE);
        emptyButton.setOnClickListener(v -> requestCalendarPermission());
    }

    private void showBlockedEmptyState() {
        recyclerView.setVisibility(View.GONE);
        emptyState.setVisibility(View.VISIBLE);
        emptyTitle.setText(R.string.permission_needed_title);
        emptyMessage.setText(R.string.permission_blocked_message);
        emptyButton.setText(R.string.open_settings);
        emptyButton.setVisibility(View.VISIBLE);
        emptyButton.setOnClickListener(v -> openAppSettings());
    }

    private void showNoEventsEmptyState() {
        recyclerView.setVisibility(View.GONE);
        emptyState.setVisibility(View.VISIBLE);
        emptyTitle.setText(R.string.no_events_title);
        emptyMessage.setText(R.string.no_events_message);
        emptyButton.setText(R.string.refresh);
        emptyButton.setVisibility(View.VISIBLE);
        emptyButton.setOnClickListener(v -> loadOrRequest());
    }

    private void openAppSettings() {
        android.content.Intent intent =
                new android.content.Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        intent.setData(Uri.fromParts("package", getPackageName(), null));
        startActivity(intent);
    }

    /** Loads events off the UI thread to keep the content provider query smooth. */
    private class LoadEventsTask extends AsyncTask<Void, Void, List<CalendarEvent>> {
        @Override
        protected List<CalendarEvent> doInBackground(Void... voids) {
            return repository.getUpcomingEvents();
        }

        @Override
        protected void onPostExecute(List<CalendarEvent> events) {
            showEvents(events);
        }
    }
}
