package com.example.nearbyweather;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class MainActivity extends AppCompatActivity implements LocationListener {

    private static final int REQUEST_LOCATION_PERMISSION = 1001;

    // OpenWeatherMap API key. Replace with your own key.
    private static final String API_KEY = "YOUR_OPENWEATHERMAP_API_KEY";
    private static final String WEATHER_URL =
            "https://api.openweathermap.org/data/2.5/weather?lat=%f&lon=%f&units=metric&appid=%s";

    private TextView tvLocation;
    private TextView tvTemperature;
    private TextView tvDescription;
    private TextView tvDetails;
    private ProgressBar progressBar;
    private Button btnRefresh;

    private LocationManager locationManager;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvLocation = findViewById(R.id.tvLocation);
        tvTemperature = findViewById(R.id.tvTemperature);
        tvDescription = findViewById(R.id.tvDescription);
        tvDetails = findViewById(R.id.tvDetails);
        progressBar = findViewById(R.id.progressBar);
        btnRefresh = findViewById(R.id.btnRefresh);

        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);

        btnRefresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                requestLocation();
            }
        });

        requestLocation();
    }

    private void requestLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED
                && ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    }, REQUEST_LOCATION_PERMISSION);
            return;
        }
        fetchLocation();
    }

    private void fetchLocation() {
        try {
            progressBar.setVisibility(View.VISIBLE);

            Location lastKnown = null;
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                lastKnown = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            }
            if (lastKnown == null
                    && locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                lastKnown = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            }

            if (lastKnown != null) {
                onLocationChanged(lastKnown);
            } else {
                String provider = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
                        ? LocationManager.GPS_PROVIDER
                        : LocationManager.NETWORK_PROVIDER;
                locationManager.requestSingleUpdate(provider, this, null);
            }
        } catch (SecurityException e) {
            progressBar.setVisibility(View.GONE);
            Toast.makeText(this, "Location permission denied", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            progressBar.setVisibility(View.GONE);
            Toast.makeText(this, "Unable to get location: " + e.getMessage(),
                    Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_LOCATION_PERMISSION) {
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                fetchLocation();
            } else {
                Toast.makeText(this, "Location permission is required.",
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    public void onLocationChanged(@NonNull Location location) {
        new FetchWeatherTask().execute(location.getLatitude(), location.getLongitude());
    }

    @Override
    public void onProviderEnabled(@NonNull String provider) {}

    @Override
    public void onProviderDisabled(@NonNull String provider) {}

    @Override
    public void onStatusChanged(String provider, int status, Bundle extras) {}

    private class FetchWeatherTask extends AsyncTask<Double, Void, String> {

        @Override
        protected String doInBackground(Double... coords) {
            HttpURLConnection connection = null;
            BufferedReader reader = null;
            try {
                double lat = coords[0];
                double lon = coords[1];
                String urlStr = String.format(java.util.Locale.US, WEATHER_URL, lat, lon, API_KEY);
                URL url = new URL(urlStr);
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);
                connection.connect();

                int code = connection.getResponseCode();
                if (code != 200) {
                    return null;
                }

                StringBuilder sb = new StringBuilder();
                reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                return sb.toString();
            } catch (Exception e) {
                return null;
            } finally {
                if (connection != null) connection.disconnect();
                try { if (reader != null) reader.close(); } catch (Exception ignored) {}
            }
        }

        @Override
        protected void onPostExecute(String result) {
            progressBar.setVisibility(View.GONE);
            if (result == null) {
                Toast.makeText(MainActivity.this,
                        "Failed to fetch weather. Check your API key or connection.",
                        Toast.LENGTH_LONG).show();
                return;
            }
            try {
                JSONObject json = new JSONObject(result);

                String city = json.optString("name", "Unknown location");
                JSONObject main = json.getJSONObject("main");
                double temp = main.getDouble("temp");
                double feels = main.optDouble("feels_like", temp);
                int humidity = main.optInt("humidity", 0);

                JSONArray weatherArr = json.getJSONArray("weather");
                JSONObject weather = weatherArr.getJSONObject(0);
                String description = weather.optString("description", "");

                JSONObject wind = json.optJSONObject("wind");
                double windSpeed = wind != null ? wind.optDouble("speed", 0) : 0;

                tvLocation.setText(city);
                tvTemperature.setText(String.format(java.util.Locale.US, "%.1f°C", temp));
                tvDescription.setText(capitalize(description));
                tvDetails.setText(String.format(java.util.Locale.US,
                        "Feels like: %.1f°C\nHumidity: %d%%\nWind: %.1f m/s",
                        feels, humidity, windSpeed));
            } catch (Exception e) {
                Toast.makeText(MainActivity.this,
                        "Error parsing weather data.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
