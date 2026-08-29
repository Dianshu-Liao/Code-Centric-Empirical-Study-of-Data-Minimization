package com.example.weatherapp;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    // IMPORTANT: Replace with your own OpenWeatherMap API key
    private static final String API_KEY = "YOUR_API_KEY_HERE";
    private static final String WEATHER_API_URL = "https://api.openweathermap.org/data/2.5/weather?lat=%f&lon=%f&appid=%s&units=metric";
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1001;

    private FusedLocationProviderClient fusedLocationClient;
    private RequestQueue requestQueue;

    private TextView textViewLocation, textViewTemperature, textViewDescription;
    private ImageView imageViewWeatherIcon;
    private ProgressBar progressBar;
    private Button buttonRefresh;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize UI components
        textViewLocation = findViewById(R.id.textViewLocation);
        textViewTemperature = findViewById(R.id.textViewTemperature);
        textViewDescription = findViewById(R.id.textViewDescription);
        imageViewWeatherIcon = findViewById(R.id.imageViewWeatherIcon);
        progressBar = findViewById(R.id.progressBar);
        buttonRefresh = findViewById(R.id.buttonRefresh);

        // Initialize services
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        requestQueue = Volley.newRequestQueue(this);

        buttonRefresh.setOnClickListener(v -> checkLocationPermissionAndFetchWeather());

        // Initial fetch
        checkLocationPermissionAndFetchWeather();
    }

    private void checkLocationPermissionAndFetchWeather() {
        if (API_KEY.equals("YOUR_API_KEY_HERE")) {
            Toast.makeText(this, R.string.api_key_missing, Toast.LENGTH_LONG).show();
            textViewLocation.setText(R.string.api_key_missing);
            return;
        }

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            // Request permissions
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION_REQUEST_CODE);
        } else {
            // Permissions already granted
            fetchLastLocation();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                fetchLastLocation();
            } else {
                Toast.makeText(this, R.string.location_permission_denied, Toast.LENGTH_SHORT).show();
                textViewLocation.setText(R.string.location_permission_denied);
            }
        }
    }

    private void fetchLastLocation() {
        setLoading(true);
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            // This check is redundant due to the initial check, but required by the IDE.
            return;
        }
        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(this, location -> {
                    if (location != null) {
                        fetchWeatherData(location.getLatitude(), location.getLongitude());
                    } else {
                        Toast.makeText(this, R.string.error_fetching_location, Toast.LENGTH_SHORT).show();
                        textViewLocation.setText(R.string.error_fetching_location);
                        setLoading(false);
                    }
                })
                .addOnFailureListener(this, e -> {
                    Toast.makeText(this, R.string.error_fetching_location, Toast.LENGTH_SHORT).show();
                    textViewLocation.setText(R.string.error_fetching_location);
                    setLoading(false);
                });
    }

    private void fetchWeatherData(double lat, double lon) {
        String url = String.format(Locale.US, WEATHER_API_URL, lat, lon, API_KEY);

        JsonObjectRequest jsonObjectRequest = new JsonObjectRequest(Request.Method.GET, url, null,
                response -> {
                    try {
                        parseAndDisplayWeather(response);
                    } catch (JSONException e) {
                        handleError(getString(R.string.error_fetching_weather));
                    }
                },
                error -> handleError(getString(R.string.error_fetching_weather))
        );

        requestQueue.add(jsonObjectRequest);
    }

    private void parseAndDisplayWeather(JSONObject response) throws JSONException {
        String cityName = response.getString("name");
        JSONObject main = response.getJSONObject("main");
        double temp = main.getDouble("temp");
        JSONObject weather = response.getJSONArray("weather").getJSONObject(0);
        String description = weather.getString("description");
        String iconCode = weather.getString("icon");

        // Capitalize description
        description = description.substring(0, 1).toUpperCase() + description.substring(1);

        textViewLocation.setText(cityName);
        textViewTemperature.setText(String.format(Locale.getDefault(), "%.0f°C", temp));
        textViewDescription.setText(description);

        String iconUrl = "https://openweathermap.org/img/wn/" + iconCode + "@2x.png";
        new ImageLoaderTask(imageViewWeatherIcon).execute(iconUrl);

        setLoading(false);
    }

    private void handleError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        textViewLocation.setText(message);
        setLoading(false);
    }

    private void setLoading(boolean isLoading) {
        if (isLoading) {
            progressBar.setVisibility(View.VISIBLE);
            textViewLocation.setVisibility(View.GONE);
            textViewTemperature.setVisibility(View.GONE);
            textViewDescription.setVisibility(View.GONE);
            imageViewWeatherIcon.setVisibility(View.GONE);
        } else {
            progressBar.setVisibility(View.GONE);
            textViewLocation.setVisibility(View.VISIBLE);
            textViewTemperature.setVisibility(View.VISIBLE);
            textViewDescription.setVisibility(View.VISIBLE);
            imageViewWeatherIcon.setVisibility(View.VISIBLE);
        }
    }
}
