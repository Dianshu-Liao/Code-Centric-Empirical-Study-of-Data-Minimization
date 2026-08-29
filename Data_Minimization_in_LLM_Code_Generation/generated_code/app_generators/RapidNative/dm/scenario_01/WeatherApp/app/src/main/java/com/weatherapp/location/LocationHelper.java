package com.weatherapp.location;

import android.annotation.SuppressLint;
import android.content.Context;
import android.location.Location;
import android.location.LocationManager;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.weatherapp.util.LogUtils;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Single-shot location helper.
 *
 * Location is fetched ONLY when the user explicitly taps "Find Nearby Weather."
 * Never requested on launch or in lifecycle callbacks.
 * Implements a 15-second timeout to prevent indefinite waiting.
 * Uses FusedLocationProviderClient with PRIORITY_BALANCED_POWER_ACCURACY
 * to minimize battery drain — high accuracy is NOT needed for weather.
 */
public final class LocationHelper {

    private static final String TAG = "LocationHelper";
    private static final long TIMEOUT_MS = 15_000; // 15 seconds
    private static final long UPDATE_INTERVAL_MS = 10_000; // Only need one fix

    private final FusedLocationProviderClient fusedClient;
    private final Context context;

    public LocationHelper(@NonNull Context context) {
        this.context = context.getApplicationContext();
        this.fusedClient = LocationServices.getFusedLocationProviderClient(this.context);
    }

    /**
     * Callback for location results.
     */
    public interface LocationCallback {
        void onLocationResult(@Nullable Location location);
        void onLocationUnavailable(@NonNull String reason);
    }

    /**
     * Requests a single fresh location fix.
     * Must be called from a user-initiated action (button press).
     *
     * @param callback Called on the main thread with the result or error.
     */
    @SuppressLint("MissingPermission") // Permission is checked BEFORE calling this method
    public void getCurrentLocation(@NonNull LocationCallback callback) {
        LocationRequest request = new LocationRequest.Builder(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY, UPDATE_INTERVAL_MS)
                .setMinUpdateIntervalMillis(5_000)
                .setMaxUpdateDelayMillis(0)
                .build();

        final AtomicBoolean callbackFired = new AtomicBoolean(false);
        final LocationCallback fusedCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult result) {
                if (callbackFired.compareAndSet(false, true)) {
                    fusedClient.removeLocationUpdates(this);
                    Location location = result.getLastLocation();
                    if (location != null) {
                        LogUtils.d(TAG, "Location obtained");
                        callback.onLocationResult(location);
                    } else {
                        callback.onLocationUnavailable("Location result was null");
                    }
                }
            }
        };

        // Timeout guard
        new android.os.Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (callbackFired.compareAndSet(false, true)) {
                fusedClient.removeLocationUpdates(fusedCallback);
                LogUtils.w(TAG, "Location request timed out");
                callback.onLocationUnavailable("Location request timed out");
            }
        }, TIMEOUT_MS);

        try {
            fusedClient.requestLocationUpdates(request, fusedCallback, Looper.getMainLooper());
        } catch (SecurityException e) {
            LogUtils.e(TAG, "Permission denied when requesting location", e);
            callback.onLocationUnavailable("Location permission not granted");
        }
    }

    /**
     * Checks whether any location provider is enabled.
     */
    public boolean isLocationEnabled() {
        LocationManager lm = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) return false;
        try {
            return lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
                    || lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
        } catch (Exception e) {
            LogUtils.e(TAG, "Error checking location status", e);
            return false;
        }
    }
}
