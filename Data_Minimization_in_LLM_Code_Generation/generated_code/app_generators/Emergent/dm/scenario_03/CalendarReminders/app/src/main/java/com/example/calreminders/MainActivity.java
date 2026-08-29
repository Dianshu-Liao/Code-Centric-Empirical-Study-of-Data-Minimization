package com.example.calreminders;

import android.Manifest;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.calreminders.data.CalendarRepository;
import com.example.calreminders.data.EventCache;
import com.example.calreminders.model.CalendarEvent;
import com.example.calreminders.ui.EventAdapter;
import com.example.calreminders.util.SecureLog;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Single-screen entry point.
 *
 * Permission policy (data-minimization / no request-all-on-launch):
 *   - READ_CALENDAR is NEVER requested in onCreate/onStart or any lifecycle
 *     callback. On launch we only show whatever is already in the local
 *     encrypted cache (no permission needed for local reads).
 *   - The runtime permission request is triggered EXCLUSIVELY by the user
 *     tapping "Refresh from Calendar" ({@link #onRefreshClicked()}).
 *   - Denial states are handled: rationale before asking, and once the system
 *     will no longer prompt (canAskAgain == false) we surface an explicit
 *     "Open Settings" action instead of dead-ending the user.
 */
public final class MainActivity extends AppCompatActivity {

    private static final int WINDOW_DAYS = 30;
    private static final int MAX_EVENTS = 100;

    private final CalendarRepository repository = new CalendarRepository();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private EventCache cache;
    private EventAdapter adapter;
    private RecyclerView list;
    private TextView emptyState;
    private ProgressBar progress;

    private androidx.activity.result.ActivityResultLauncher<String> permissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        cache = new EventCache(this);

        list = findViewById(R.id.events_list);
        emptyState = findViewById(R.id.empty_state);
        progress = findViewById(R.id.progress);
        Button refresh = findViewById(R.id.refresh_button);

        adapter = new EventAdapter();
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        // Registered in onCreate (required by the API), but the request itself
        // is only ever launched from the user-initiated refresh handler below.
        permissionLauncher = registerForActivityResult(
                new androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (granted) {
                        importFromCalendar();
                    } else {
                        handlePermissionDenied();
                    }
                });

        refresh.setOnClickListener(v -> onRefreshClicked());

        // Launch-time: show cached (local, non-permissioned) data only.
        loadFromCache();
    }

    // ---- User-initiated flow -------------------------------------------------

    private void onRefreshClicked() {
        if (hasCalendarPermission()) {
            importFromCalendar();
        } else if (shouldShowRequestPermissionRationale(Manifest.permission.READ_CALENDAR)) {
            showRationaleThenRequest();
        } else {
            // First ask, or permanently denied — try to request; the result
            // callback distinguishes the two cases.
            permissionLauncher.launch(Manifest.permission.READ_CALENDAR);
        }
    }

    private void showRationaleThenRequest() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.app_name)
                .setMessage(R.string.permission_rationale)
                .setPositiveButton(android.R.string.ok,
                        (d, w) -> permissionLauncher.launch(Manifest.permission.READ_CALENDAR))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void handlePermissionDenied() {
        boolean canAskAgain =
                shouldShowRequestPermissionRationale(Manifest.permission.READ_CALENDAR);
        if (canAskAgain) {
            // Denied once: explain and stop here; user can retry via the button.
            new AlertDialog.Builder(this)
                    .setMessage(R.string.permission_rationale)
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
        } else {
            // Permanently blocked: offer a route to Settings, never dead-end.
            new AlertDialog.Builder(this)
                    .setMessage(R.string.permission_denied)
                    .setPositiveButton(R.string.open_settings, (d, w) -> openAppSettings())
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
        }
    }

    private void openAppSettings() {
        android.content.Intent intent =
                new android.content.Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        intent.setData(Uri.fromParts("package", getPackageName(), null));
        startActivity(intent);
    }

    private boolean hasCalendarPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR)
                == PackageManager.PERMISSION_GRANTED;
    }

    // ---- Data loading --------------------------------------------------------

    private void importFromCalendar() {
        setLoading(true);
        executor.execute(() -> {
            List<CalendarEvent> events =
                    repository.loadUpcoming(getApplicationContext(), WINDOW_DAYS, MAX_EVENTS);
            cache.replaceAll(events);
            runOnUiThread(() -> {
                setLoading(false);
                render(events);
            });
        });
    }

    private void loadFromCache() {
        executor.execute(() -> {
            List<CalendarEvent> events = cache.queryUpcoming(MAX_EVENTS);
            runOnUiThread(() -> render(events));
        });
    }

    private void render(List<CalendarEvent> events) {
        adapter.setItems(events);
        boolean empty = events.isEmpty();
        emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        list.setVisibility(empty ? View.GONE : View.VISIBLE);
        SecureLog.d("Rendered events count=" + events.size());
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
