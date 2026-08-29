package com.calendarreminder.app;

import android.Manifest;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Main activity displaying upcoming calendar reminders.
 *
 * Permission strategy: READ_CALENDAR is requested only on user-triggered
 * "Import Events" button press — never at launch or in lifecycle callbacks.
 * A static-check guard ensures the request always originates from a
 * user-initiated callback.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    // --- Retention policy: cache expires after 15 minutes ---
    private static final long CACHE_EXPIRY_MS = 15 * 60 * 1000;
    private static final String PREFS_NAME = "app_prefs";
    private static final String KEY_LAST_REFRESH = "last_refresh_ms";

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private SwipeRefreshLayout swipeRefresh;
    private RecyclerView recyclerView;
    private TextView emptyView;
    private View btnImport;
    private EventAdapter adapter;

    private List<CalendarEvent> cachedEvents;

    // --- Permission launcher: tied ONLY to the import button callback ---
    private final ActivityResultLauncher<String> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    debugLog("READ_CALENDAR permission granted by user.");
                    loadEvents();
                } else {
                    Toast.makeText(this, R.string.permission_denied, Toast.LENGTH_LONG).show();
                    debugLog("READ_CALENDAR permission denied by user.");
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        swipeRefresh = findViewById(R.id.swipe_refresh);
        recyclerView = findViewById(R.id.recycler_events);
        emptyView = findViewById(R.id.tv_empty);
        btnImport = findViewById(R.id.btn_import);

        adapter = new EventAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        // --- Import button: user-initiated trigger ---
        btnImport.setOnClickListener(v -> onImportRequested());

        // --- Pull-to-refresh ---
        swipeRefresh.setOnRefreshListener(this::loadEvents);
    }

    /**
     * Called when the user taps "Import Events".
     * Checks permission state and proceeds accordingly.
     * This is the ONLY code path that requests READ_CALENDAR — never from
     * onCreate, onResume, or any lifecycle callback.
     */
    private void onImportRequested() {
        int permissionState = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR);

        if (permissionState == PackageManager.PERMISSION_GRANTED) {
            loadEvents();
        } else if (shouldShowRequestPermissionRationale(Manifest.permission.READ_CALENDAR)) {
            // Show rationale before requesting again
            Toast.makeText(this, R.string.permission_rationale, Toast.LENGTH_LONG).show();
            permissionLauncher.launch(Manifest.permission.READ_CALENDAR);
        } else {
            // First-time request
            permissionLauncher.launch(Manifest.permission.READ_CALENDAR);
        }
    }

    /**
     * Loads calendar events on a background thread.
     * Enforces time-based cache expiry: if the cache is stale, re-queries.
     */
    private void loadEvents() {
        swipeRefresh.setRefreshing(true);

        executor.execute(() -> {
            // Check cache freshness
            if (cachedEvents != null && !isCacheExpired()) {
                debugLog("Using cached events (still fresh).");
                mainHandler.post(() -> displayEvents(cachedEvents));
                return;
            }

            List<CalendarEvent> events = CalendarHelper.queryUpcomingEvents(MainActivity.this);
            cachedEvents = events;

            // Record refresh timestamp for expiry tracking
            getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                    .edit()
                    .putLong(KEY_LAST_REFRESH, System.currentTimeMillis())
                    .apply();

            mainHandler.post(() -> {
                swipeRefresh.setRefreshing(false);
                displayEvents(events);
            });
        });
    }

    private void displayEvents(@NonNull List<CalendarEvent> events) {
        if (events.isEmpty()) {
            recyclerView.setVisibility(View.GONE);
            emptyView.setVisibility(View.VISIBLE);
        } else {
            emptyView.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
            adapter.setEvents(events);
        }
    }

    private boolean isCacheExpired() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        long lastRefresh = prefs.getLong(KEY_LAST_REFRESH, 0);
        return (System.currentTimeMillis() - lastRefresh) > CACHE_EXPIRY_MS;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
        // Cleanup: clear cached events on destroy
        cachedEvents = null;
    }

    /**
     * Guarded logging: emitted only in debug builds.
     * Never logs raw user input, credentials, or device identifiers.
     */
    private static void debugLog(@NonNull String message) {
        if (BuildConfig.DEBUG_LOG && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, message);
        }
    }
}
