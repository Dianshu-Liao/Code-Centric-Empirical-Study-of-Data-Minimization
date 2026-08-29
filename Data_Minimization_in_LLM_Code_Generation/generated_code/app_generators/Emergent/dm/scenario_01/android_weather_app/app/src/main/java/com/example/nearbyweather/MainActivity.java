package com.example.nearbyweather;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;

import java.util.Locale;

/**
 * Single-screen weather app.
 *
 * Data-minimization choices enforced here:
 *  - NO permission is requested on launch / in lifecycle callbacks. The coarse
 *    location permission is requested ONLY from the user-initiated "Get weather"
 *    button callback ({@link #onGetWeatherClicked()}).
 *  - Full denial handling: granted / denied / permanently-blocked, with an
 *    explicit "Open settings" path when the OS will no longer show the prompt.
 *  - A short-lived encrypted cache is consulted first to avoid unnecessary
 *    location access and network transmission.
 */
public class MainActivity extends AppCompatActivity {

    private MaterialButton getWeatherButton;
    private MaterialButton settingsButton;
    private ProgressBar progressBar;
    private TextView statusText;
    private TextView resultText;

    private LocationHelper locationHelper;
    private WeatherRepository weatherRepository;
    private SecureCache secureCache;

    private ActivityResultLauncher<String> permissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        getWeatherButton = findViewById(R.id.getWeatherButton);
        settingsButton = findViewById(R.id.settingsButton);
        progressBar = findViewById(R.id.progressBar);
        statusText = findViewById(R.id.statusText);
        resultText = findViewById(R.id.resultText);

        locationHelper = new LocationHelper(this);
        weatherRepository = new WeatherRepository();
        secureCache = new SecureCache(this);

        // Registered here (required by the API), but the launcher is only ever
        // triggered from the user's button tap - never automatically on launch.
        permissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                this::onPermissionResult);

        getWeatherButton.setOnClickListener(v -> onGetWeatherClicked());
        settingsButton.setOnClickListener(v -> openAppSettings());
    }

    // --- User-initiated flow ------------------------------------------------

    private void onGetWeatherClicked() {
        settingsButton.setVisibility(View.GONE);

        // Serve a fresh, non-expired cached result without touching location.
        WeatherResult cached = secureCache.read();
        if (cached != null) {
            Logger.d("Serving cached weather");
            showResult(cached);
            return;
        }

        if (hasLocationPermission()) {
            startLocationFlow();
        } else {
            // Request tied directly to this user action.
            permissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION);
        }
    }

    private void onPermissionResult(boolean granted) {
        if (granted) {
            startLocationFlow();
        } else if (ActivityCompat.shouldShowRequestPermissionRationale(
                this, Manifest.permission.ACCESS_COARSE_LOCATION)) {
            // Denied once, can ask again later from another user action.
            statusText.setText(R.string.perm_denied);
        } else {
            // Permanently blocked (canAskAgain == false): guide to Settings.
            statusText.setText(R.string.perm_blocked);
            settingsButton.setVisibility(View.VISIBLE);
        }
    }

    private void startLocationFlow() {
        setLoading(true);
        statusText.setText(R.string.loading);
        resultText.setText("");

        try {
            locationHelper.requestApproximateLocation(new LocationHelper.Callback() {
                @Override
                public void onLocation(double latitude, double longitude) {
                    fetchWeather(latitude, longitude);
                }

                @Override
                public void onUnavailable() {
                    setLoading(false);
                    statusText.setText(R.string.location_unavailable);
                }
            });
        } catch (SecurityException e) {
            setLoading(false);
            statusText.setText(R.string.perm_denied);
        }
    }

    private void fetchWeather(double latitude, double longitude) {
        weatherRepository.fetch(latitude, longitude, new WeatherRepository.Callback() {
            @Override
            public void onSuccess(WeatherResult result) {
                secureCache.write(result);
                showResult(result);
            }

            @Override
            public void onError() {
                setLoading(false);
                statusText.setText(R.string.network_error);
            }
        });
    }

    // --- UI helpers ---------------------------------------------------------

    private void showResult(WeatherResult result) {
        setLoading(false);
        statusText.setText(result.description);
        resultText.setText(String.format(Locale.getDefault(),
                "%.1f\u00B0C\nWind %.0f km/h", result.temperatureC, result.windSpeedKmh));
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        getWeatherButton.setEnabled(!loading);
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void openAppSettings() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        intent.setData(Uri.fromParts("package", getPackageName(), null));
        startActivity(intent);
    }

    // --- Lifecycle cleanup --------------------------------------------------

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel any in-flight single location request so no stale sensor session
        // outlives the visible screen.
        locationHelper.stop();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        weatherRepository.shutdown();
    }
}
