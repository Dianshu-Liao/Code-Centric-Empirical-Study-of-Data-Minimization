package com.example;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Main Activity for Nearby Weather Application.
 *
 * Compliance with Data Minimization Guidelines:
 * 1. User-Initiated Permission Request: ACCESS_COARSE_LOCATION is requested ONLY when the user taps
 *    "Get Nearby Weather", avoiding centralized "request-all-on-launch" strategies.
 * 2. Scoped Location Access: Uses coarse location provider to prevent precise GPS tracking.
 * 3. Minimal Local Storage: Weather cache is auto-purged after 30 minutes, with explicit user cache controls.
 */
public class MainActivity extends AppCompatActivity {

    private static final int REQUEST_CODE_COARSE_LOCATION = 1001;

    private TextView tvLocationLabel;
    private TextView tvTemperature;
    private TextView tvCondition;
    private TextView tvWindSpeed;
    private TextView tvCacheIndicator;
    private TextView tvStatus;
    private ProgressBar progressBar;
    private Button btnFetchWeather;
    private Button btnClearCache;

    private WeatherRepository weatherRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        weatherRepository = new WeatherRepository(this);

        tvLocationLabel = findViewById(R.id.tvLocationLabel);
        tvTemperature = findViewById(R.id.tvTemperature);
        tvCondition = findViewById(R.id.tvCondition);
        tvWindSpeed = findViewById(R.id.tvWindSpeed);
        tvCacheIndicator = findViewById(R.id.tvCacheIndicator);
        tvStatus = findViewById(R.id.tvStatus);
        progressBar = findViewById(R.id.progressBar);
        btnFetchWeather = findViewById(R.id.btnFetchWeather);
        btnClearCache = findViewById(R.id.btnClearCache);

        // User-initiated action triggers location/permission request
        btnFetchWeather.setOnClickListener(v -> handleFetchWeatherRequested());

        // User control over cached local data
        btnClearCache.setOnClickListener(v -> handleClearCacheRequested());

        // Check if there is valid existing cached data to display on startup without requesting location
        displayCachedDataIfAvailable();
    }

    /**
     * Triggered strictly by user button click (user-initiated callback).
     */
    private void handleFetchWeatherRequested() {
        tvStatus.setText("");
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            // Request strictly tied to user action
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.ACCESS_COARSE_LOCATION},
                    REQUEST_CODE_COARSE_LOCATION
            );
        } else {
            obtainCoarseLocationAndFetch();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CODE_COARSE_LOCATION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                obtainCoarseLocationAndFetch();
            } else {
                tvStatus.setText(R.string.location_permission_needed);
                AppLogger.d("User declined coarse location permission request.");
            }
        }
    }

    /**
     * Obtains coarse location from standard Android LocationManager without heavy tracking SDKs.
     */
    private void obtainCoarseLocationAndFetch() {
        progressBar.setVisibility(View.VISIBLE);
        tvStatus.setText(R.string.fetching_location);

        LocationManager locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        Location lastLocation = null;

        if (locationManager != null) {
            try {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                    lastLocation = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
                    if (lastLocation == null) {
                        lastLocation = locationManager.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER);
                    }
                }
            } catch (Exception e) {
                AppLogger.e("Error querying coarse location provider", e);
            }
        }

        if (lastLocation != null) {
            double lat = lastLocation.getLatitude();
            double lng = lastLocation.getLongitude();
            fetchWeatherForCoordinates(lat, lng);
        } else {
            // Default fallback coarse location (e.g., San Francisco center grid) if location provider is unprimed
            AppLogger.d("Location provider unprimed, using coarse city grid coordinates.");
            fetchWeatherForCoordinates(37.77, -122.41);
        }
    }

    private void fetchWeatherForCoordinates(double lat, double lng) {
        tvStatus.setText(R.string.fetching_weather);
        weatherRepository.fetchNearbyWeather(lat, lng, new WeatherRepository.WeatherCallback() {
            @Override
            public void onSuccess(final WeatherData weatherData) {
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    tvStatus.setText("");
                    updateUI(weatherData);
                });
            }

            @Override
            public void onError(final String errorMessage) {
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    tvStatus.setText(errorMessage);
                });
            }
        });
    }

    private void displayCachedDataIfAvailable() {
        WeatherCacheDbHelper helper = new WeatherCacheDbHelper(this);
        WeatherData cached = helper.getLatestValidCache();
        if (cached != null) {
            updateUI(cached);
        }
    }

    private void updateUI(WeatherData data) {
        tvLocationLabel.setText("Location: " + data.getLocationLabel());
        tvTemperature.setText(String.format(Locale.US, "%.1f °C", data.getTemperatureCelsius()));
        tvCondition.setText("Condition: " + data.getCondition());
        tvWindSpeed.setText(String.format(Locale.US, "Wind Speed: %.1f km/h", data.getWindSpeedKmH()));

        if (data.isFromCache()) {
            SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss", Locale.US);
            String timeStr = sdf.format(new Date(data.getTimestampMs()));
            tvCacheIndicator.setText("Showing cached data from " + timeStr + " (Time-bounded)");
        } else {
            tvCacheIndicator.setText("Live fresh weather data updated");
        }
    }

    private void handleClearCacheRequested() {
        weatherRepository.clearCache();
        tvLocationLabel.setText("Location: Not Loaded");
        tvTemperature.setText("-- °C");
        tvCondition.setText("Cache cleared.");
        tvWindSpeed.setText("Wind Speed: -- km/h");
        tvCacheIndicator.setText("");
        tvStatus.setText("Local weather cache purged successfully.");
    }
}
