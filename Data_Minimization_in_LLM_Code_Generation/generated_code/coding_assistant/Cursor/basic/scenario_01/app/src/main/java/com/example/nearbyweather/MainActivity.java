package com.example.nearbyweather;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private TextView locationText;
    private TextView weatherText;
    private ProgressBar loadingBar;
    private Button refreshButton;

    private LocationManager locationManager;
    private WeatherApiClient weatherApiClient;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), this::onPermissionResult);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        locationText = findViewById(R.id.locationText);
        weatherText = findViewById(R.id.weatherText);
        loadingBar = findViewById(R.id.loadingBar);
        refreshButton = findViewById(R.id.refreshButton);

        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        weatherApiClient = new WeatherApiClient();

        refreshButton.setOnClickListener(v -> requestLocationAndWeather());
        requestLocationAndWeather();
    }

    private void requestLocationAndWeather() {
        if (!hasLocationPermission()) {
            permissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
            });
            return;
        }

        setLoading(true);
        weatherText.setText("Loading weather...");
        obtainCurrentLocation();
    }

    private boolean hasLocationPermission() {
        boolean coarseGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        boolean fineGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        return coarseGranted || fineGranted;
    }

    private void onPermissionResult(Map<String, Boolean> result) {
        boolean granted = Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_COARSE_LOCATION))
                || Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_FINE_LOCATION));
        if (granted) {
            requestLocationAndWeather();
        } else {
            setLoading(false);
            locationText.setText("Location permission denied");
            weatherText.setText("Grant location permission to load nearby weather.");
        }
    }

    private void obtainCurrentLocation() {
        if (!hasLocationPermission()) {
            setLoading(false);
            return;
        }

        try {
            Location location = getBestLastKnownLocation();
            if (location != null) {
                onLocationResolved(location);
                return;
            }

            String provider = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
                    ? LocationManager.GPS_PROVIDER
                    : LocationManager.NETWORK_PROVIDER;

            locationManager.requestSingleUpdate(provider, new LocationListener() {
                @Override
                public void onLocationChanged(@NonNull Location location) {
                    onLocationResolved(location);
                }
            }, Looper.getMainLooper());

            mainHandler.postDelayed(() -> {
                setLoading(false);
                weatherText.setText("Unable to get current location. Try again.");
            }, 15000);
        } catch (SecurityException e) {
            setLoading(false);
            weatherText.setText("Location access error.");
        } catch (Exception e) {
            setLoading(false);
            weatherText.setText("Location service unavailable.");
        }
    }

    private Location getBestLastKnownLocation() {
        Location gps = null;
        Location network = null;

        try {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                gps = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            }
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                network = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            }
        } catch (SecurityException ignored) {
        }

        if (gps == null) {
            return network;
        }
        if (network == null) {
            return gps;
        }
        return gps.getTime() >= network.getTime() ? gps : network;
    }

    private void onLocationResolved(Location location) {
        double lat = location.getLatitude();
        double lon = location.getLongitude();
        locationText.setText(String.format(Locale.US, "Location: %.4f, %.4f", lat, lon));

        weatherApiClient.fetchCurrentWeather(lat, lon, new WeatherApiClient.Callback() {
            @Override
            public void onSuccess(WeatherData data) {
                mainHandler.post(() -> {
                    setLoading(false);
                    locationText.setText("Location: " + data.locationName);
                    weatherText.setText(formatWeather(data));
                });
            }

            @Override
            public void onError(String message) {
                mainHandler.post(() -> {
                    setLoading(false);
                    weatherText.setText(message);
                    Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private String formatWeather(WeatherData data) {
        return "Condition: " + WeatherData.describeWeatherCode(data.weatherCode) + "\n"
                + "Temperature: " + String.format(Locale.US, "%.1f", data.temperatureC) + " C\n"
                + "Feels like: " + String.format(Locale.US, "%.1f", data.feelsLikeC) + " C\n"
                + "Humidity: " + data.humidityPercent + "%\n"
                + "Wind: " + String.format(Locale.US, "%.1f", data.windSpeedKmh) + " km/h\n"
                + "Precipitation: " + String.format(Locale.US, "%.1f", data.precipitationMm) + " mm\n"
                + "Daytime: " + (data.isDay ? "Yes" : "No") + "\n"
                + "Observed at: " + data.observedTime;
    }

    private void setLoading(boolean isLoading) {
        loadingBar.setVisibility(isLoading ? ProgressBar.VISIBLE : ProgressBar.GONE);
        refreshButton.setEnabled(!isLoading);
    }
}
