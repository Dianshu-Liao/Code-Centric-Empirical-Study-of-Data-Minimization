package com.weatherapp;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.google.android.material.button.MaterialButton;
import com.weatherapp.data.WeatherEntity;
import com.weatherapp.util.LogUtils;
import com.weatherapp.viewmodel.WeatherViewModel;
import com.weatherapp.worker.CacheCleanupWorker;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private static final String[] LOCATION_PERMISSIONS = {
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
    };

    private WeatherViewModel viewModel;

    private CardView cardWeather;
    private MaterialButton btnFindWeather;
    private MaterialButton btnRetry;
    private android.view.View layoutError;
    private android.view.View layoutLoading;
    private android.widget.ProgressBar progressBar;
    private android.widget.TextView tvLoading;
    private android.widget.TextView tvCityName;
    private android.widget.TextView tvWeatherDesc;
    private android.widget.TextView tvTemperature;
    private android.widget.TextView tvFeelsLike;
    private android.widget.TextView tvHumidityValue;
    private android.widget.TextView tvWindValue;
    private android.widget.TextView tvPressureValue;
    private android.widget.TextView tvLastUpdated;
    private android.widget.TextView tvError;

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    result -> {
                        boolean granted = Boolean.TRUE.equals(
                                result.get(Manifest.permission.ACCESS_FINE_LOCATION))
                                || Boolean.TRUE.equals(
                                result.get(Manifest.permission.ACCESS_COARSE_LOCATION));

                        if (granted) {
                            LogUtils.d(TAG, "Location permission granted, fetching weather");
                            viewModel.refreshWeather();
                        } else {
                            LogUtils.w(TAG, "Location permission denied");
                            showPermissionDeniedDialog();
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        viewModel = new ViewModelProvider(this).get(WeatherViewModel.class);
        bindViews();
        observeViewModel();
        setupClickListeners();
        scheduleCleanupWorker();
    }

    private void bindViews() {
        cardWeather = findViewById(R.id.card_weather);
        btnFindWeather = findViewById(R.id.btn_find_weather);
        btnRetry = findViewById(R.id.btn_retry);
        layoutError = findViewById(R.id.layout_error);
        layoutLoading = findViewById(R.id.layout_loading);
        progressBar = findViewById(R.id.progress_bar);
        tvLoading = findViewById(R.id.tv_loading);
        tvCityName = findViewById(R.id.tv_city_name);
        tvWeatherDesc = findViewById(R.id.tv_weather_desc);
        tvTemperature = findViewById(R.id.tv_temperature);
        tvFeelsLike = findViewById(R.id.tv_feels_like);
        tvHumidityValue = findViewById(R.id.tv_humidity_value);
        tvWindValue = findViewById(R.id.tv_wind_value);
        tvPressureValue = findViewById(R.id.tv_pressure_value);
        tvLastUpdated = findViewById(R.id.tv_last_updated);
        tvError = findViewById(R.id.tv_error);
    }

    private void observeViewModel() {
        viewModel.isLoading().observe(this, loading -> {
            boolean isLoading = Boolean.TRUE.equals(loading);
            layoutLoading.setVisibility(isLoading ? android.view.View.VISIBLE : android.view.View.GONE);
            progressBar.setVisibility(isLoading ? android.view.View.VISIBLE : android.view.View.GONE);
            tvLoading.setVisibility(isLoading ? android.view.View.VISIBLE : android.view.View.GONE);
            btnFindWeather.setEnabled(!isLoading);
            if (isLoading) {
                cardWeather.setVisibility(android.view.View.GONE);
                layoutError.setVisibility(android.view.View.GONE);
                tvLastUpdated.setVisibility(android.view.View.GONE);
            }
        });

        viewModel.getErrorMessage().observe(this, error -> {
            if (error != null) {
                layoutError.setVisibility(android.view.View.VISIBLE);
                tvError.setText(error);
                cardWeather.setVisibility(android.view.View.GONE);
                tvLastUpdated.setVisibility(android.view.View.GONE);
            } else {
                layoutError.setVisibility(android.view.View.GONE);
            }
        });

        viewModel.getLatestWeather().observe(this, this::updateWeatherCard);
    }

    private void setupClickListeners() {
        btnFindWeather.setOnClickListener(v -> {
            if (hasLocationPermission()) {
                viewModel.refreshWeather();
            } else {
                requestLocationPermission();
            }
        });

        btnRetry.setOnClickListener(v -> {
            viewModel.clearError();
            btnFindWeather.performClick();
        });
    }

    private void updateWeatherCard(WeatherEntity weather) {
        if (weather == null) return;

        String cityName = weather.getCityName();
        tvCityName.setText(cityName != null ? cityName : "Unknown Location");

        String desc = weather.getDescription();
        tvWeatherDesc.setText(desc != null && !desc.isEmpty()
                ? capitalize(desc) : "\u2014");

        tvTemperature.setText(getString(R.string.label_temperature_format,
                Math.round(weather.getTemperature())));

        tvFeelsLike.setText(getString(R.string.label_feels_like_format,
                Math.round(weather.getFeelsLike())));

        tvHumidityValue.setText(getString(R.string.label_humidity_format,
                weather.getHumidity()));

        tvWindValue.setText(getString(R.string.label_wind_format,
                weather.getWindSpeed()));

        tvPressureValue.setText(getString(R.string.label_pressure_format,
                weather.getPressure()));

        String timeStr = new SimpleDateFormat("h:mm a", Locale.getDefault())
                .format(new Date(weather.getTimestamp()));
        tvLastUpdated.setText(getString(R.string.label_last_updated_format, timeStr));

        cardWeather.setVisibility(android.view.View.VISIBLE);
        tvLastUpdated.setVisibility(android.view.View.VISIBLE);
        layoutError.setVisibility(android.view.View.GONE);
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestLocationPermission() {
        boolean shouldShowRationale =
                shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)
                        || shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION);

        if (shouldShowRationale) {
            new AlertDialog.Builder(this)
                    .setTitle("Location Needed")
                    .setMessage(getString(R.string.location_permission_rationale))
                    .setPositiveButton("Continue", (dialog, which) ->
                            locationPermissionLauncher.launch(LOCATION_PERMISSIONS))
                    .setNegativeButton("Not Now", null)
                    .show();
        } else {
            locationPermissionLauncher.launch(LOCATION_PERMISSIONS);
        }
    }

    private void showPermissionDeniedDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Permission Required")
                .setMessage("Location permission is needed to find weather near you. "
                        + "You can grant it from App Settings.")
                .setPositiveButton("Open Settings", (dialog, which) -> {
                    Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                    intent.setData(Uri.fromParts("package", getPackageName(), null));
                    startActivity(intent);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void scheduleCleanupWorker() {
        PeriodicWorkRequest cleanupRequest = new PeriodicWorkRequest.Builder(
                CacheCleanupWorker.class, 6, TimeUnit.HOURS)
                .addTag("weather_cache_cleanup")
                .build();

        WorkManager.getInstance(this)
                .enqueueUniquePeriodicWork(
                        "weather_cache_cleanup",
                        ExistingPeriodicWorkPolicy.KEEP,
                        cleanupRequest);
    }

    @NonNull
    private String capitalize(@NonNull String text) {
        if (text.isEmpty()) return text;
        return text.substring(0, 1).toUpperCase() + text.substring(1);
    }
}
