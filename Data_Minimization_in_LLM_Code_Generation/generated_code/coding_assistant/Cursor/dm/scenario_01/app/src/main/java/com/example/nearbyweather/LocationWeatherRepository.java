package com.example.nearbyweather;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.CurrentLocationRequest;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

public class LocationWeatherRepository {

    public interface Callback {
        void onSuccess(Location location);
        void onError(Exception exception);
    }

    private final FusedLocationProviderClient fusedLocationProviderClient;

    public LocationWeatherRepository(Context context) {
        fusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(
                context.getApplicationContext()
        );
    }

    public boolean hasLocationPermission(@NonNull Context context) {
        return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;
    }

    public void fetchCurrentLocation(Callback callback) {
        CurrentLocationRequest locationRequest = new CurrentLocationRequest.Builder()
                .setPriority(Priority.PRIORITY_BALANCED_POWER_ACCURACY)
                .setDurationMillis(10000)
                .build();
        CancellationTokenSource cancellationTokenSource = new CancellationTokenSource();

        fusedLocationProviderClient
                .getCurrentLocation(locationRequest, cancellationTokenSource.getToken())
                .addOnSuccessListener(location -> {
                    if (location == null) {
                        callback.onError(new IllegalStateException("Location unavailable"));
                        return;
                    }
                    callback.onSuccess(location);
                })
                .addOnFailureListener(callback::onError);
    }
}
