package com.example.nearbyweather;

import android.content.Context;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

/**
 * Obtains a SINGLE, approximate location fix using the platform
 * {@link LocationManager} only.
 *
 * Data-minimization choices:
 *  - Uses the OS location provider directly instead of embedding a third-party
 *    location SDK, so no extra SDK data collection is introduced.
 *  - Requests exactly one update and immediately removes the listener; the app
 *    never subscribes to continuous or background location.
 *  - Prefers the NETWORK provider (coarse) and never enables high-accuracy GPS.
 *
 * The caller is responsible for ensuring ACCESS_COARSE_LOCATION has been granted
 * via a user-initiated flow before invoking {@link #requestApproximateLocation}.
 */
final class LocationHelper {

    interface Callback {
        void onLocation(double latitude, double longitude);
        void onUnavailable();
    }

    private final LocationManager locationManager;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private LocationListener activeListener;

    LocationHelper(Context context) {
        this.locationManager =
                (LocationManager) context.getApplicationContext()
                        .getSystemService(Context.LOCATION_SERVICE);
    }

    /**
     * @throws SecurityException if the coarse-location permission is not granted.
     */
    void requestApproximateLocation(final Callback callback) {
        if (locationManager == null) {
            callback.onUnavailable();
            return;
        }

        String provider = pickCoarseProvider();
        if (provider == null) {
            callback.onUnavailable();
            return;
        }

        // Use a recent cached fix if available to avoid powering up sensors at all.
        Location last = locationManager.getLastKnownLocation(provider);
        if (last != null && isFresh(last)) {
            callback.onLocation(last.getLatitude(), last.getLongitude());
            return;
        }

        activeListener = new LocationListener() {
            @Override
            public void onLocationChanged(@NonNull Location location) {
                stop();
                callback.onLocation(location.getLatitude(), location.getLongitude());
            }

            @Override public void onProviderDisabled(@NonNull String p) { }
            @Override public void onProviderEnabled(@NonNull String p) { }
        };

        locationManager.requestSingleUpdate(provider, activeListener, Looper.getMainLooper());

        // Bound the wait so the UI never hangs waiting for a fix.
        mainHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (activeListener != null) {
                    stop();
                    callback.onUnavailable();
                }
            }
        }, 15_000L);
    }

    /** Cancels any in-flight request; call from lifecycle teardown. */
    void stop() {
        if (activeListener != null && locationManager != null) {
            locationManager.removeUpdates(activeListener);
        }
        activeListener = null;
        mainHandler.removeCallbacksAndMessages(null);
    }

    private String pickCoarseProvider() {
        if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
            return LocationManager.NETWORK_PROVIDER;
        }
        if (locationManager.isProviderEnabled(LocationManager.PASSIVE_PROVIDER)) {
            return LocationManager.PASSIVE_PROVIDER;
        }
        return null;
    }

    private boolean isFresh(Location location) {
        long ageMs = System.currentTimeMillis() - location.getTime();
        return ageMs >= 0 && ageMs < 5 * 60 * 1000L; // 5 minutes
    }
}
