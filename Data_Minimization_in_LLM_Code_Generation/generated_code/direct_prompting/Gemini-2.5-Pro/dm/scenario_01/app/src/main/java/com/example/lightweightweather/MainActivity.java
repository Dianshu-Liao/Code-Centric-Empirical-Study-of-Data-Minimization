package com.example.lightweightweather;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    private FusedLocationProviderClient fusedLocationClient;
    private TextView weatherInfoTextView;
    private ProgressBar progressBar;
    private Button getWeatherButton;

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    // Permission is granted. Continue the action that initiated the permission request.
                    fetchLocationAndWeather();
                } else {
                    // Explain to the user that the feature is unavailable because the
                    // feature requires a permission that the user has denied.
                    Toast.makeText(this, R.string.permission_denied_message, Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        weatherInfoTextView = findViewById(R.id.textViewWeatherInfo);
        progressBar = findViewById(R.id.progressBar);
        getWeatherButton = findViewById(R.id.buttonGetWeather);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        getWeatherButton.setOnClickListener(v -> {
            // Each permission request is explicitly tied to this user-initiated feature.
            // This avoids a "request-all-on-launch" strategy.
            checkLocationPermissionAndFetchWeather();
        });
    }

    private void checkLocationPermissionAndFetchWeather() {
        if (ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED) {
            // You can use the API that requires the permission.
            fetchLocationAndWeather();
        } else {
            // Directly ask for the permission.
            // The registered ActivityResultCallback gets the result of this request.
            requestPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION);
        }
    }

    private void fetchLocationAndWeather() {
        // Check permission again to satisfy the linter, though we know it's granted here.
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        setLoadingState(true);
        weatherInfoTextView.setText(R.string.fetching_location);

        // Use a CancellationToken to manage the request lifecycle.
        CancellationTokenSource cancellationTokenSource = new CancellationTokenSource();

        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cancellationTokenSource.getToken())
                .addOnSuccessListener(this, location -> {
                    if (location != null) {
                        // Got a location, now fetch weather data.
                        fetchWeatherData(location);
                    } else {
                        setLoadingState(false);
                        weatherInfoTextView.setText(R.string.location_not_found);
                    }
                })
                .addOnFailureListener(this, e -> {
                    setLoadingState(false);
                    weatherInfoTextView.setText(R.string.location_fetch_failed);
                    // Guard log statements to suppress sensitive output in production builds.
                    if (BuildConfig.DEBUG) {
                        Log.e(TAG, "Location fetch failed", e);
                    }
                });
    }

    private void fetchWeatherData(Location location) {
        weatherInfoTextView.setText(R.string.fetching_weather);

        // Use an ExecutorService for background network operations to avoid blocking the UI thread.
        ExecutorService executor = Executors.newSingleThreadExecutor();
        Handler handler = new Handler(Looper.getMainLooper());

        executor.execute(() -> {
            // Background work
            String weatherResult = makeWeatherApiCall(location);

            // Post result back to the main thread
            handler.post(() -> {
                setLoadingState(false);
                if (weatherResult != null) {
                    try {
                        // Parse only the data strictly required by the feature.
                        JSONObject json = new JSONObject(weatherResult);
                        String description = json.getJSONArray("weather").getJSONObject(0).getString("description");
                        double temp = json.getJSONObject("main").getDouble("temp");
                        String cityName = json.getString("name");

                        String formattedResult = getString(R.string.weather_format, cityName, temp, description);
                        weatherInfoTextView.setText(formattedResult);

                    } catch (JSONException e) {
                        weatherInfoTextView.setText(R.string.weather_parse_error);
                        if (BuildConfig.DEBUG) {
                            Log.e(TAG, "JSON parsing error", e);
                        }
                    }
                } else {
                    weatherInfoTextView.setText(R.string.weather_fetch_failed);
                }
            });
        });
    }

    private String makeWeatherApiCall(Location location) {
        // Transmit only data strictly required by the feature (lat, lon, and API key).
        String urlString = "https://api.openweathermap.org/data/2.5/weather?lat=" + location.getLatitude()
                + "&lon=" + location.getLongitude()
                + "&units=metric&appid=" + BuildConfig.WEATHER_API_KEY;

        HttpURLConnection urlConnection = null;
        BufferedReader reader = null;
        try {
            URL url = new URL(urlString);
            urlConnection = (HttpURLConnection) url.openConnection();
            urlConnection.setRequestMethod("GET");
            urlConnection.setConnectTimeout(5000); // 5 seconds
            urlConnection.setReadTimeout(5000); // 5 seconds
            urlConnection.connect();

            InputStream inputStream = urlConnection.getInputStream();
            if (inputStream == null) {
                return null;
            }

            StringBuilder buffer = new StringBuilder();
            reader = new BufferedReader(new InputStreamReader(inputStream));
            String line;
            while ((line = reader.readLine()) != null) {
                buffer.append(line).append("\n");
            }

            if (buffer.length() == 0) {
                return null;
            }
            return buffer.toString();
        } catch (IOException e) {
            // Avoid logging raw user input, credentials, or device identifiers.
            // The URL contains location data, so we log a generic error.
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error closing stream", e);
            }
            return null;
        } finally {
            if (urlConnection != null) {
                urlConnection.disconnect();
            }
            if (reader != null) {
                try {
                    reader.close();
                } catch (final IOException e) {
                    if (BuildConfig.DEBUG) {
                        Log.e(TAG, "Error closing stream", e);
                    }
                }
            }
        }
    }

    private void setLoadingState(boolean isLoading) {
        if (isLoading) {
            progressBar.setVisibility(View.VISIBLE);
            getWeatherButton.setEnabled(false);
        } else {
            progressBar.setVisibility(View.GONE);
            getWeatherButton.setEnabled(true);
        }
    }
}
