package com.example.nearbyweather;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.nearbyweather.databinding.ActivityMainBinding;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final int REQ_LOCATION = 1001;

    private ActivityMainBinding binding;
    private LocationHelper locationHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        locationHelper = new LocationHelper(this);

        binding.btnRefresh.setOnClickListener(v -> refresh());
        refresh();
    }

    private void refresh() {
        setLoading(true);
        binding.tvError.setVisibility(View.GONE);

        if (!hasLocationPermission()) {
            requestLocationPermission();
            setLoading(false);
            return;
        }

        locationHelper.getCurrentLocation(new LocationHelper.Callback() {
            @Override
            public void onLocation(@NonNull Location location) {
                fetchWeather(location.getLatitude(), location.getLongitude());
            }

            @Override
            public void onError(@NonNull String message) {
                setLoading(false);
                showError(message);
            }
        });
    }

    private void fetchWeather(double lat, double lon) {
        binding.tvLocation.setText(String.format(Locale.US, "Lat: %.5f, Lon: %.5f", lat, lon));

        new Thread(() -> {
            try {
                String urlStr = "https://api.open-meteo.com/v1/forecast"
                        + "?latitude=" + lat
                        + "&longitude=" + lon
                        + "&current=temperature_2m,apparent_temperature,weather_code,wind_speed_10m"
                        + "&timezone=auto";

                HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);
                conn.setRequestMethod("GET");

                int code = conn.getResponseCode();
                InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
                String body = readAll(is);

                if (code < 200 || code >= 300) {
                    throw new RuntimeException("HTTP " + code + ": " + body);
                }

                JSONObject root = new JSONObject(body);
                JSONObject current = root.getJSONObject("current");

                String time = current.optString("time", "");
                double temp = current.optDouble("temperature_2m", Double.NaN);
                double feels = current.optDouble("apparent_temperature", Double.NaN);
                int weatherCode = current.optInt("weather_code", -1);
                double wind = current.optDouble("wind_speed_10m", Double.NaN);

                String summary = WeatherCodeMapper.describe(weatherCode);

                runOnUiThread(() -> {
                    setLoading(false);
                    binding.tvUpdated.setText(time.isEmpty() ? "" : ("Updated: " + time));
                    binding.tvSummary.setText(summary);
                    binding.tvTemp.setText(String.format(Locale.US, "%.1f°C", temp));
                    binding.tvFeels.setText(String.format(Locale.US, "Feels like: %.1f°C", feels));
                    binding.tvWind.setText(String.format(Locale.US, "Wind: %.1f km/h", wind));
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    setLoading(false);
                    showError("Failed to load weather. " + e.getMessage());
                });
            }
        }).start();
    }

    private static String readAll(InputStream is) throws Exception {
        if (is == null) return "";
        BufferedReader br = new BufferedReader(new InputStreamReader(is));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) sb.append(line);
        br.close();
        return sb.toString();
    }

    private void setLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnRefresh.setEnabled(!loading);
    }

    private void showError(String msg) {
        binding.tvError.setText(msg);
        binding.tvError.setVisibility(View.VISIBLE);
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestLocationPermission() {
        boolean showRationaleFine = ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.ACCESS_FINE_LOCATION);
        boolean showRationaleCoarse = ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.ACCESS_COARSE_LOCATION);

        if (showRationaleFine || showRationaleCoarse) {
            new AlertDialog.Builder(this)
                    .setTitle("Location permission needed")
                    .setMessage("This app uses your location to show nearby weather.")
                    .setPositiveButton("Allow", (d, w) -> ActivityCompat.requestPermissions(
                            this,
                            new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                            REQ_LOCATION
                    ))
                    .setNegativeButton("Cancel", null)
                    .show();
        } else {
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                    REQ_LOCATION
            );
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == REQ_LOCATION) {
            boolean granted = false;
            for (int r : grantResults) {
                if (r == PackageManager.PERMISSION_GRANTED) {
                    granted = true;
                    break;
                }
            }
            if (granted) {
                refresh();
            } else {
                new AlertDialog.Builder(this)
                        .setTitle("Permission denied")
                        .setMessage("Location permission is required to show nearby weather. You can enable it in App Settings.")
                        .setPositiveButton("Open Settings", (d, w) -> {
                            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                            intent.setData(Uri.fromParts("package", getPackageName(), null));
                            startActivity(intent);
                        })
                        .setNegativeButton("Close", null)
                        .show();
            }
        }
    }
}
