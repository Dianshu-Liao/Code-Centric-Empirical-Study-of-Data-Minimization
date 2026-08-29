package com.example.nearbyweather;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.nearbyweather.model.WeatherResponse;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private TextView statusTextView;
    private TextView locationTextView;
    private TextView temperatureTextView;
    private TextView windTextView;
    private TextView weatherCodeTextView;
    private TextView updatedAtTextView;

    private LocationWeatherRepository locationRepository;
    private WeatherApiClient weatherApiClient;

    private final ActivityResultLauncher<String> locationPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    isGranted -> {
                        if (isGranted) {
                            loadWeatherByCurrentLocation();
                        } else {
                            renderError(getString(R.string.permission_denied_message));
                        }
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        locationRepository = new LocationWeatherRepository(this);
        weatherApiClient = new WeatherApiClient();

        statusTextView = findViewById(R.id.text_status);
        locationTextView = findViewById(R.id.text_location);
        temperatureTextView = findViewById(R.id.text_temperature);
        windTextView = findViewById(R.id.text_wind);
        weatherCodeTextView = findViewById(R.id.text_weather_code);
        updatedAtTextView = findViewById(R.id.text_updated_at);
        Button refreshButton = findViewById(R.id.btn_refresh_weather);

        refreshButton.setOnClickListener(view -> onUserRequestWeather());
    }

    private void onUserRequestWeather() {
        if (locationRepository.hasLocationPermission(this)) {
            loadWeatherByCurrentLocation();
        } else {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION);
        }
    }

    private void loadWeatherByCurrentLocation() {
        renderLoading(getString(R.string.loading_location));
        locationRepository.fetchCurrentLocation(new LocationWeatherRepository.Callback() {
            @Override
            public void onSuccess(android.location.Location location) {
                double lat = location.getLatitude();
                double lon = location.getLongitude();
                fetchWeather(lat, lon);
            }

            @Override
            public void onError(Exception exception) {
                runOnUiThread(() -> renderError(getString(R.string.location_failed)));
            }
        });
    }

    private void fetchWeather(double lat, double lon) {
        runOnUiThread(() -> renderLoading(getString(R.string.loading_weather)));
        weatherApiClient.fetchCurrentWeather(lat, lon, new WeatherApiClient.Callback() {
            @Override
            public void onSuccess(WeatherResponse weatherResponse) {
                runOnUiThread(() -> renderWeather(weatherResponse));
            }

            @Override
            public void onError(Exception exception) {
                runOnUiThread(() -> renderError(getString(R.string.weather_failed)));
            }
        });
    }

    private void renderLoading(@NonNull String message) {
        statusTextView.setText(message);
        locationTextView.setText("");
        temperatureTextView.setText("");
        windTextView.setText("");
        weatherCodeTextView.setText("");
        updatedAtTextView.setText("");
    }

    private void renderError(@NonNull String message) {
        statusTextView.setText(message);
    }

    private void renderWeather(@NonNull WeatherResponse weather) {
        statusTextView.setText(getString(R.string.weather_loaded));
        locationTextView.setText(
                String.format(
                        Locale.US,
                        "%s %.4f, %.4f",
                        getString(R.string.label_location),
                        weather.getLatitude(),
                        weather.getLongitude()
                )
        );
        temperatureTextView.setText(
                String.format(
                        Locale.US,
                        "%s %.1f\u00b0C",
                        getString(R.string.label_temperature),
                        weather.getTemperatureCelsius()
                )
        );
        windTextView.setText(
                String.format(
                        Locale.US,
                        "%s %.1f km/h",
                        getString(R.string.label_wind),
                        weather.getWindSpeedKmh()
                )
        );
        weatherCodeTextView.setText(
                String.format(
                        Locale.US,
                        "%s %d",
                        getString(R.string.label_weather_code),
                        weather.getWeatherCode()
                )
        );
        updatedAtTextView.setText(
                String.format(
                        Locale.US,
                        "%s %s",
                        getString(R.string.label_updated_at),
                        weather.getFetchedAtIso()
                )
        );
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                && statusTextView.getText().toString().isEmpty()) {
            statusTextView.setText(getString(R.string.tap_to_load));
        }
    }
}
