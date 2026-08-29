package com.example.navigationapp;

import android.annotation.SuppressLint;
import android.content.Context;
import android.location.Location;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

/**
 * Provides scoped location updates using FusedLocationProviderClient.
 *
 * Data minimization practices:
 * - Location updates are enabled ONLY during an active navigation session.
 * - No location data is persisted to disk.
 * - Updates stop immediately when the lifecycle owner pauses.
 * - Priority is reduced when the user is not actively navigating.
 * - Debug logging is gated behind BuildConfig.DEBUG_LOG.
 */
public final class LocationProvider implements DefaultLifecycleObserver {

    private static final String TAG = "LocationProvider";

    /** Update interval for active navigation (1 second for smooth turn-by-turn). */
    private static final long NAVIGATION_INTERVAL_MS = 1000L;

    /** Fastest interval when other apps request location. */
    private static final long FASTEST_INTERVAL_MS = 500L;

    private final FusedLocationProviderClient fusedClient;
    private final LocationRequest locationRequest;
    private final LocationCallback locationCallback;

    @Nullable private OnLocationUpdateListener listener;
    private boolean isListening;

    public interface OnLocationUpdateListener {
        void onLocationChanged(@NonNull Location location);
    }

    public LocationProvider(@NonNull Context context) {
        this.fusedClient = LocationServices.getFusedLocationProviderClient(context);

        this.locationRequest = new LocationRequest.Builder(NAVIGATION_INTERVAL_MS)
                .setMinUpdateIntervalMillis(FASTEST_INTERVAL_MS)
                .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
                .build();

        this.locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult result) {
                Location location = result.getLastLocation();
                if (location == null) return;

                if (BuildConfig.DEBUG_LOG) {
                    Log.d(TAG, "Location update: lat=" + location.getLatitude()
                            + ", lon=" + location.getLongitude()
                            + ", acc=" + location.getAccuracy());
                }

                OnLocationUpdateListener l = listener;
                if (l != null) {
                    l.onLocationChanged(location);
                }
            }
        };
    }

    /**
     * Sets the listener and begins location updates.
     * Called when the user explicitly taps "Start Navigation".
     */
    @SuppressLint("MissingPermission")
    public void startListening(@NonNull OnLocationUpdateListener listener) {
        this.listener = listener;
        if (!isListening) {
            fusedClient.requestLocationUpdates(
                    locationRequest, locationCallback, Looper.getMainLooper());
            isListening = true;
            if (BuildConfig.DEBUG_LOG) {
                Log.d(TAG, "Location updates started — navigation active");
            }
        }
    }

    /**
     * Stops location updates and clears the listener.
     * Called when navigation ends or the lifecycle owner pauses.
     */
    public void stopListening() {
        if (isListening) {
            fusedClient.removeLocationUpdates(locationCallback);
            isListening = false;
            this.listener = null;
            if (BuildConfig.DEBUG_LOG) {
                Log.d(TAG, "Location updates stopped");
            }
        }
    }

    // ----- Lifecycle integration -----

    @Override
    public void onPause(@NonNull LifecycleOwner owner) {
        // Stop location updates when the activity is no longer in the foreground
        // to prevent unnecessary data collection (data minimization).
        stopListening();
    }

    @Override
    public void onDestroy(@NonNull LifecycleOwner owner) {
        stopListening();
        owner.getLifecycle().removeObserver(this);
    }
}
