package com.example.navigationapp;

import android.Manifest;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import java.util.Locale;

/**
 * Main activity — entry point for the turn-by-turn navigation app.
 *
 * Data minimization practices:
 * - Location permission is requested ONLY when the user explicitly taps "Start Navigation."
 * - No permission is requested at launch or in lifecycle callbacks.
 * - Navigation state is held in-memory and discarded when navigation ends.
 * - No location history is persisted.
 * - Debug logging is gated behind BuildConfig.DEBUG_LOG.
 */
public final class MainActivity extends AppCompatActivity
        implements DefaultLifecycleObserver {

    private static final String TAG = "MainActivity";

    // ----- UI elements -----
    private TextView statusText;
    private TextView instructionText;
    private TextView distanceText;
    private TextView progressText;
    private ProgressBar navigationProgress;
    private ImageView maneuverIcon;
    private Button startButton;
    private Button stopButton;
    private View navigationPanel;
    private View idlePanel;

    // ----- Navigation components -----
    @Nullable private LocationProvider locationProvider;
    @Nullable private NavigationManager navigationManager;
    @Nullable private NavigationService navigationService;
    private boolean isServiceBound;

    // ----- Permission launcher (user-initiated only) -----
    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    result -> {
                        Boolean fineGranted = result.get(Manifest.permission.ACCESS_FINE_LOCATION);
                        Boolean coarseGranted = result.get(Manifest.permission.ACCESS_COARSE_LOCATION);

                        if (Boolean.TRUE.equals(fineGranted) || Boolean.TRUE.equals(coarseGranted)) {
                            // Permissions granted — begin navigation.
                            beginNavigation();
                        } else {
                            statusText.setText(R.string.permission_denied);
                            if (BuildConfig.DEBUG_LOG) {
                                Log.w(TAG, "Location permission denied by user");
                            }
                        }
                    });

    // ----- Service connection -----
    private final ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(@NonNull ComponentName name, @NonNull IBinder service) {
            NavigationService.NavigationBinder binder =
                    (NavigationService.NavigationBinder) service;
            navigationService = binder.getService();
            isServiceBound = true;

            // The service is now ready; wire it up.
            LocationProvider lp = locationProvider;
            NavigationManager nm = navigationManager;
            NavigationService ns = navigationService;
            if (lp != null && nm != null && ns != null) {
                ns.startNavigation(lp, nm, navigationListener);
            }

            if (BuildConfig.DEBUG_LOG) {
                Log.d(TAG, "NavigationService bound");
            }
        }

        @Override
        public void onServiceDisconnected(@NonNull ComponentName name) {
            navigationService = null;
            isServiceBound = false;
        }
    };

    // ----- Navigation update listener (runs on main thread) -----
    private final NavigationManager.OnNavigationUpdateListener navigationListener =
            new NavigationManager.OnNavigationUpdateListener() {
                @Override
                public void onStepChanged(@NonNull DirectionStep nextStep) {
                    instructionText.setText(nextStep.instruction);
                    distanceText.setText(formatDistance(nextStep.distanceMeters));
                    maneuverIcon.setImageResource(iconForManeuver(nextStep.maneuverType));

                    if (BuildConfig.DEBUG_LOG) {
                        Log.d(TAG, "Step changed: " + nextStep.instruction);
                    }
                }

                @Override
                public void onArrived() {
                    statusText.setText(R.string.arrived);
                    instructionText.setText(R.string.arrived_message);
                    distanceText.setText("");
                    progressText.setText("");
                    navigationProgress.setProgress(100, true);
                    maneuverIcon.setImageResource(android.R.drawable.ic_menu_compass);
                    transitionToIdle();

                    if (BuildConfig.DEBUG_LOG) {
                        Log.d(TAG, "Arrived at destination");
                    }
                }

                @Override
                public void onProgressUpdate(double remainingMeters, double fractionComplete) {
                    int percent = (int) Math.round(fractionComplete * 100.0);
                    navigationProgress.setProgress(percent, true);
                    progressText.setText(getString(
                            R.string.progress_format,
                            formatDistance(remainingMeters),
                            percent));
                }
            };

    // ----- Activity lifecycle -----

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Bind views.
        statusText = findViewById(R.id.status_text);
        instructionText = findViewById(R.id.instruction_text);
        distanceText = findViewById(R.id.distance_text);
        progressText = findViewById(R.id.progress_text);
        navigationProgress = findViewById(R.id.navigation_progress);
        maneuverIcon = findViewById(R.id.maneuver_icon);
        startButton = findViewById(R.id.start_button);
        stopButton = findViewById(R.id.stop_button);
        navigationPanel = findViewById(R.id.navigation_panel);
        idlePanel = findViewById(R.id.idle_panel);

        // Start button — explicitly user-initiated.
        // Permission request is tied to this button, NOT to onCreate/onResume.
        startButton.setOnClickListener(v -> onStartNavigationClicked());

        // Stop button.
        stopButton.setOnClickListener(v -> onStopNavigationClicked());

        // Observe lifecycle for cleanup.
        getLifecycle().addObserver(this);

        // Initial state: idle.
        transitionToIdle();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        cleanupNavigation();
    }

    @Override
    public void onPause(@NonNull LifecycleOwner owner) {
        // Lifecycle-aware: LocationProvider will stop on pause via its own observer.
        // No additional action needed here — data collection pauses automatically.
    }

    @Override
    public void onDestroy(@NonNull LifecycleOwner owner) {
        cleanupNavigation();
    }

    // ----- Button handlers -----

    /**
     * Handles the "Start Navigation" button press.
     * Permission request is scoped to this user-initiated callback.
     */
    private void onStartNavigationClicked() {
        // Check if permissions are already granted.
        if (hasLocationPermission()) {
            beginNavigation();
        } else {
            // Request permissions inline — tied to the user's button tap.
            // On Android 12+ (API 31), we request FINE and COARSE together.
            permissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    /**
     * Handles the "Stop Navigation" button press.
     * Discards all ephemeral navigation state.
     */
    private void onStopNavigationClicked() {
        stopNavigation();
        if (BuildConfig.DEBUG_LOG) {
            Log.d(TAG, "Navigation stopped by user");
        }
    }

    // ----- Navigation control -----

    /**
     * Begins a new navigation session after permissions are confirmed.
     */
    private void beginNavigation() {
        transitionToNavigating();

        // Create ephemeral instances — no persistence.
        locationProvider = new LocationProvider(this);
        getLifecycle().addObserver(locationProvider);

        navigationManager = new NavigationManager();

        // Bind to and start the foreground service.
        Intent serviceIntent = new Intent(this, NavigationService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }
        bindService(serviceIntent, serviceConnection, Context.BIND_AUTO_CREATE);

        if (BuildConfig.DEBUG_LOG) {
            Log.d(TAG, "Navigation session started");
        }
    }

    /**
     * Stops navigation and discards all ephemeral state.
     * Called on user stop, arrival, or activity destruction.
     */
    private void stopNavigation() {
        // Tell the service to stop.
        NavigationService ns = navigationService;
        if (ns != null && isServiceBound) {
            ns.stopNavigation();
            unbindService(serviceConnection);
            isServiceBound = false;
            navigationService = null;
        }

        // Discard in-activity state.
        LocationProvider lp = locationProvider;
        if (lp != null) {
            lp.stopListening();
            getLifecycle().removeObserver(lp);
            locationProvider = null;
        }

        if (navigationManager != null) {
            navigationManager.stop();
            navigationManager = null;
        }

        transitionToIdle();
    }

    private void cleanupNavigation() {
        stopNavigation();
    }

    // ----- UI state transitions -----

    private void transitionToIdle() {
        idlePanel.setVisibility(View.VISIBLE);
        navigationPanel.setVisibility(View.GONE);
        startButton.setVisibility(View.VISIBLE);
        stopButton.setVisibility(View.GONE);
        statusText.setText(R.string.ready);
    }

    private void transitionToNavigating() {
        idlePanel.setVisibility(View.GONE);
        navigationPanel.setVisibility(View.VISIBLE);
        startButton.setVisibility(View.GONE);
        stopButton.setVisibility(View.VISIBLE);
        statusText.setText(R.string.navigating);
        navigationProgress.setProgress(0, true);
        instructionText.setText(R.string.preparing);
        distanceText.setText("");
        progressText.setText("");
    }

    // ----- Permission helpers -----

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    // ----- Icon mapping -----

    private int iconForManeuver(@NonNull String type) {
        switch (type) {
            case "straight":
                return android.R.drawable.arrow_up_float;
            case "left":
                return android.R.drawable.ic_media_previous;
            case "right":
                return android.R.drawable.ic_media_next;
            case "uturn":
                return android.R.drawable.ic_menu_revert;
            case "arrive":
                return android.R.drawable.ic_menu_compass;
            default:
                return android.R.drawable.ic_menu_directions;
        }
    }

    // ----- Formatting -----

    @NonNull
    private static String formatDistance(double meters) {
        if (meters >= 1000.0) {
            return String.format(Locale.US, "%.1f km", meters / 1000.0);
        }
        return String.format(Locale.US, "%.0f m", meters);
    }
}
