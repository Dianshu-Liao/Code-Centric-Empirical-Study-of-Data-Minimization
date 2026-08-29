package com.example.nearbyweather;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private TextView statusText;
    private TextView weatherText;
    private Button actionButton;
    private ProgressBar progress;

    private FusedLocationProviderClient fusedLocationClient;
    private final ExecutorService networkExecutor = Executors.newSingleThreadExecutor();

    private ActivityResultLauncher<String> locationPermissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        statusText = findViewById(R.id.statusText);
        weatherText = findViewById(R.id.weatherText);
        actionButton = findViewById(R.id.actionButton);
        progress = findViewById(R.id.progress);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        locationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (granted) {
                        fetchNearbyWeatherUserInitiated();
                    } else {
                        setLoading(false);
                        statusText.setText(R.string.permission_denied);
                    }
                }
        );

        actionButton.setOnClickListener(v -> fetchNearbyWeatherUserInitiated());
    }

    private void fetchNearbyWeatherUserInitiated() {
        // Data minimization: request permission only when user taps the button.
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            statusText.setText(R.string.permission_needed);
            weatherText.setText("");
            setLoading(false);
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION);
            return;
        }

        setLoading(true);
        statusText.setText(R.string.getting_location);
        weatherText.setText("");

        // Use last known location to minimize active sensor usage.
        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(this, location -> {
                    if (location == null) {
                        setLoading(false);
                        statusText.setText(R.string.location_unavailable);
                        return;
                    }
                    fetchWeatherForLocation(location);
                })
                .addOnFailureListener(this, e -> {
                    setLoading(false);
                    statusText.setText(R.string.location_failed);
                    if (BuildConfig.DEBUG) {
                        // Avoid logging sensitive data; only log exception class in debug.
                        android.util.Log.d("NearbyWeather", "Location failure: " + e.getClass().getSimpleName());
                    }
                });
    }

    private void fetchWeatherForLocation(@NonNull Location location) {
        // Data minimization: only transmit coarse lat/lon (rounded) needed for weather.
        final double lat = roundTo3Decimals(location.getLatitude());
        final double lon = roundTo3Decimals(location.getLongitude());

        statusText.setText(getString(R.string.fetching_weather, lat, lon));

        networkExecutor.execute(() -> {
            HttpURLConnection conn = null;
            try {
                // Open-Meteo: no API key required.
                // Only request current weather fields needed for display.
                String urlStr = String.format(Locale.US,
                        "https://api.open-meteo.com/v1/forecast?latitude=%.3f&longitude=%.3f&current=temperature_2m,weather_code,wind_speed_10m&timezone=auto",
                        lat, lon);

                URL url = new URL(urlStr);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(10_000);
                conn.setReadTimeout(10_000);

                int code = conn.getResponseCode();
                InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
                String body = readAll(is);

                if (code < 200 || code >= 300) {
                    postError(getString(R.string.weather_failed_http, code));
                    if (BuildConfig.DEBUG) {
                        android.util.Log.d("NearbyWeather", "HTTP error " + code);
                    }
                    return;
                }

                JSONObject root = new JSONObject(body);
                JSONObject current = root.optJSONObject("current");
                if (current == null) {
                    postError(getString(R.string.weather_parse_failed));
                    return;
                }

                double temp = current.optDouble("temperature_2m", Double.NaN);
                double wind = current.optDouble("wind_speed_10m", Double.NaN);
                int weatherCode = current.optInt("weather_code", -1);

                String summary = WeatherCodeMapper.toSummary(weatherCode);

                String display = getString(
                        R.string.weather_display,
                        formatNumber(temp), getString(R.string.unit_c),
                        summary,
                        formatNumber(wind), getString(R.string.unit_kmh)
                );

                runOnUiThread(() -> {
                    setLoading(false);
                    statusText.setText(R.string.weather_ready);
                    weatherText.setText(display);
                });

            } catch (Exception e) {
                postError(getString(R.string.weather_failed));
                if (BuildConfig.DEBUG) {
                    android.util.Log.d("NearbyWeather", "Network failure: " + e.getClass().getSimpleName());
                }
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    private void postError(@NonNull String message) {
        runOnUiThread(() -> {
            setLoading(false);
            statusText.setText(message);
            weatherText.setText("");
        });
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        actionButton.setEnabled(!loading);
    }

    private static String readAll(@NonNull InputStream is) throws Exception {
        BufferedReader br = new BufferedReader(new InputStreamReader(is));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) sb.append(line);
        return sb.toString();
    }

    private static double roundTo3Decimals(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }

    private static String formatNumber(double v) {
        if (Double.isNaN(v)) return "—";
        if (Math.abs(v - Math.rint(v)) < 1e-9) return String.format(Locale.US, "%.0f", v);
        return String.format(Locale.US, "%.1f", v);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        networkExecutor.shutdownNow();
    }
}
