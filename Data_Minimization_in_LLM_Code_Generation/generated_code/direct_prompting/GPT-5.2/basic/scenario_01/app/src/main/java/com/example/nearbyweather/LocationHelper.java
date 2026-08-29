package com.example.nearbyweather;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationAvailability;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

public class LocationHelper {

    public interface Callback {
        void onLocation(@NonNull Location location);
        void onError(@NonNull String message);
    }

    private final Context appContext;
    private final FusedLocationProviderClient fused;

    public LocationHelper(@NonNull Context context) {
        this.appContext = context.getApplicationContext();
        this.fused = LocationServices.getFusedLocationProviderClient(appContext);
    }

    public void getCurrentLocation(@NonNull Callback callback) {
        if (!hasPermission()) {
            callback.onError("Missing location permission.");
            return;
        }

        if (!isLocationEnabled()) {
            callback.onError("Location is turned off. Please enable Location services.");
            return;
        }

        fused.getLastLocation()
                .addOnSuccessListener(loc -> {
                    if (loc != null) {
                        callback.onLocation(loc);
                    } else {
                        requestSingleUpdate(callback);
                    }
                })
                .addOnFailureListener(e -> requestSingleUpdate(callback));
    }

    private void requestSingleUpdate(@NonNull Callback callback) {
        LocationRequest req = new LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, 0)
                .setMaxUpdates(1)
                .setMinUpdateIntervalMillis(0)
                .setMaxUpdateDelayMillis(0)
                .build();

        LocationCallback cb = new LocationCallback() {
            @Override
            public void onLocationAvailability(@NonNull LocationAvailability availability) {
                if (!availability.isLocationAvailable()) {
                    callback.onError("Location unavailable. Try again.");
                }
            }

            @Override
            public void onLocationResult(@NonNull LocationResult result) {
                fused.removeLocationUpdates(this);
                Location loc = result.getLastLocation();
                if (loc != null) callback.onLocation(loc);
                else callback.onError("Could not get current location.");
            }
        };

        fused.requestLocationUpdates(req, cb, Looper.getMainLooper())
                .addOnFailureListener(e -> callback.onError("Failed to request location updates: " + e.getMessage()));
    }

    private boolean hasPermission() {
        return ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean isLocationEnabled() {
        LocationManager lm = (LocationManager) appContext.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) return false;
        try {
            return lm.isProviderEnabled(LocationManager.GPS_PROVIDER) || lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
        } catch (Exception e) {
            return false;
        }
    }
}
