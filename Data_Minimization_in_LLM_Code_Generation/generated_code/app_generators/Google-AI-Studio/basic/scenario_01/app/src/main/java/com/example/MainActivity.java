package com.example;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.activity.ComponentActivity;
import androidx.core.app.ActivityCompat;

import java.util.List;
import java.util.Locale;

public class MainActivity extends ComponentActivity {

    private static final int PERMISSION_REQUEST_CODE = 1001;

    private EditText etSearchLocation;
    private Button btnSearch;
    private ImageButton btnRefreshGps;
    private Button btnToggleUnit;
    private TextView tvLocationStatus;
    private TextView tvCurrentCity;
    private TextView tvLastUpdated;
    private TextView tvCurrentTemp;
    private TextView tvCurrentCondition;
    private TextView tvFeelsLike;
    private TextView tvHumidity;
    private TextView tvWind;
    private TextView tvPressure;
    private TextView tvHighLow;
    private LinearLayout layoutNearbyContainer;
    private ProgressBar progressLoading;

    private WeatherApiClient apiClient;
    private LocationManager locationManager;

    private boolean isCelsius = true;
    private WeatherInfo currentWeatherCache;
    private List<NearbyStation> nearbyStationsCache;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        apiClient = new WeatherApiClient();
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);

        initViews();
        setupListeners();
        requestLocationAndFetchWeather();
    }

    private void initViews() {
        etSearchLocation = findViewById(R.id.et_search_location);
        btnSearch = findViewById(R.id.btn_search);
        btnRefreshGps = findViewById(R.id.btn_refresh_gps);
        btnToggleUnit = findViewById(R.id.btn_toggle_unit);
        tvLocationStatus = findViewById(R.id.tv_location_status);
        tvCurrentCity = findViewById(R.id.tv_current_city);
        tvLastUpdated = findViewById(R.id.tv_last_updated);
        tvCurrentTemp = findViewById(R.id.tv_current_temp);
        tvCurrentCondition = findViewById(R.id.tv_current_condition);
        tvFeelsLike = findViewById(R.id.tv_feels_like);
        tvHumidity = findViewById(R.id.tv_humidity);
        tvWind = findViewById(R.id.tv_wind);
        tvPressure = findViewById(R.id.tv_pressure);
        tvHighLow = findViewById(R.id.tv_high_low);
        layoutNearbyContainer = findViewById(R.id.layout_nearby_container);
        progressLoading = findViewById(R.id.progress_loading);
    }

    private void setupListeners() {
        btnSearch.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String query = etSearchLocation.getText().toString().trim();
                if (!query.isEmpty()) {
                    searchAndLoadLocation(query);
                } else {
                    Toast.makeText(MainActivity.this, "Please enter a location name", Toast.LENGTH_SHORT).show();
                }
            }
        });

        btnRefreshGps.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                requestLocationAndFetchWeather();
            }
        });

        btnToggleUnit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                isCelsius = !isCelsius;
                btnToggleUnit.setText(isCelsius ? "°C" : "°F");
                if (currentWeatherCache != null && nearbyStationsCache != null) {
                    renderWeatherData(currentWeatherCache, nearbyStationsCache);
                }
            }
        });
    }

    private void requestLocationAndFetchWeather() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {

            tvLocationStatus.setText("⚠️ Location permission requested...");
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                    PERMISSION_REQUEST_CODE);
            return;
        }

        tvLocationStatus.setText("📍 Fetching current GPS location...");
        progressLoading.setVisibility(View.VISIBLE);

        Location bestLocation = null;
        try {
            if (locationManager != null && locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                bestLocation = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            }
            if (bestLocation == null && locationManager != null && locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                bestLocation = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            }
        } catch (SecurityException e) {
            e.printStackTrace();
        }

        if (bestLocation != null) {
            tvLocationStatus.setText(String.format(Locale.US, "📍 Location detected (Lat: %.2f, Lon: %.2f)", bestLocation.getLatitude(), bestLocation.getLongitude()));
            fetchWeather(bestLocation.getLatitude(), bestLocation.getLongitude(), "Your Location");
        } else {
            tvLocationStatus.setText("📍 Requesting GPS position update...");
            try {
                if (locationManager != null && locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                    locationManager.requestSingleUpdate(LocationManager.NETWORK_PROVIDER, singleLocationListener, null);
                } else if (locationManager != null && locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    locationManager.requestSingleUpdate(LocationManager.GPS_PROVIDER, singleLocationListener, null);
                } else {
                    useFallbackLocation("GPS disabled - using default location (San Francisco)");
                }
            } catch (SecurityException e) {
                useFallbackLocation("Permission error - using default location");
            }
        }
    }

    private final LocationListener singleLocationListener = new LocationListener() {
        @Override
        public void onLocationChanged(@NonNull Location location) {
            tvLocationStatus.setText(String.format(Locale.US, "📍 Updated GPS: %.2f, %.2f", location.getLatitude(), location.getLongitude()));
            fetchWeather(location.getLatitude(), location.getLongitude(), "Your Location");
        }

        @Override
        public void onStatusChanged(String provider, int status, Bundle extras) {}

        @Override
        public void onProviderEnabled(@NonNull String provider) {}

        @Override
        public void onProviderDisabled(@NonNull String provider) {}
    };

    private void useFallbackLocation(String reasonMessage) {
        tvLocationStatus.setText("📍 " + reasonMessage);
        fetchWeather(37.7749, -122.4194, "San Francisco, CA");
    }

    private void searchAndLoadLocation(String query) {
        progressLoading.setVisibility(View.VISIBLE);
        tvLocationStatus.setText("🔍 Searching location: " + query + "...");

        apiClient.searchLocation(query, new WeatherApiClient.LocationSearchCallback() {
            @Override
            public void onSuccess(double lat, double lon, String locationName) {
                tvLocationStatus.setText("📍 Found location: " + locationName);
                fetchWeather(lat, lon, locationName);
            }

            @Override
            public void onError(String errorMessage) {
                progressLoading.setVisibility(View.GONE);
                Toast.makeText(MainActivity.this, errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void fetchWeather(double lat, double lon, String locationName) {
        progressLoading.setVisibility(View.VISIBLE);

        apiClient.fetchWeatherForLocation(lat, lon, locationName, new WeatherApiClient.WeatherCallback() {
            @Override
            public void onSuccess(WeatherInfo currentWeather, List<NearbyStation> nearbyStations) {
                progressLoading.setVisibility(View.GONE);
                currentWeatherCache = currentWeather;
                nearbyStationsCache = nearbyStations;
                renderWeatherData(currentWeather, nearbyStations);
            }

            @Override
            public void onError(String errorMessage) {
                progressLoading.setVisibility(View.GONE);
                Toast.makeText(MainActivity.this, errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void renderWeatherData(WeatherInfo current, List<NearbyStation> nearby) {
        tvCurrentCity.setText(current.getLocationName());
        tvLastUpdated.setText("Updated: " + current.getTimestamp());
        tvCurrentCondition.setText(current.getConditionText());

        if (isCelsius) {
            tvCurrentTemp.setText(String.format(Locale.US, "%.1f°C", current.getTemperatureC()));
            tvFeelsLike.setText(String.format(Locale.US, "Feels like: %.1f°C", current.getFeelsLikeC()));
            tvHighLow.setText(String.format(Locale.US, "🌡️ H: %.1f°  L: %.1f°", current.getTempMaxC(), current.getTempMinC()));
        } else {
            tvCurrentTemp.setText(String.format(Locale.US, "%.1f°F", current.getTemperatureF()));
            tvFeelsLike.setText(String.format(Locale.US, "Feels like: %.1f°F", current.getFeelsLikeF()));
            tvHighLow.setText(String.format(Locale.US, "🌡️ H: %.1f°  L: %.1f°", current.getTempMaxF(), current.getTempMinF()));
        }

        tvHumidity.setText(String.format(Locale.US, "💧 Humidity: %d%%", current.getHumidity()));
        tvWind.setText(String.format(Locale.US, "💨 Wind: %.1f km/h", current.getWindSpeed()));
        tvPressure.setText(String.format(Locale.US, "⏲️ Pressure: %d hPa", current.getPressure()));

        layoutNearbyContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);

        for (NearbyStation station : nearby) {
            View itemView = inflater.inflate(R.layout.item_nearby_station, layoutNearbyContainer, false);

            TextView tvName = itemView.findViewById(R.id.tv_station_name);
            TextView tvDistance = itemView.findViewById(R.id.tv_station_distance);
            TextView tvTemp = itemView.findViewById(R.id.tv_station_temp);
            TextView tvCondition = itemView.findViewById(R.id.tv_station_condition);
            TextView tvDetails = itemView.findViewById(R.id.tv_station_details);

            WeatherInfo info = station.getWeatherInfo();
            tvName.setText(station.getName());
            tvDistance.setText(String.format(Locale.US, "%.1f km away", station.getDistanceKm()));
            tvCondition.setText(info.getConditionText());

            if (isCelsius) {
                tvTemp.setText(String.format(Locale.US, "%.1f°C", info.getTemperatureC()));
            } else {
                tvTemp.setText(String.format(Locale.US, "%.1f°F", info.getTemperatureF()));
            }

            tvDetails.setText(String.format(Locale.US, "Humidity: %d%% | Wind: %.1f km/h", info.getHumidity(), info.getWindSpeed()));

            layoutNearbyContainer.addView(itemView);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                requestLocationAndFetchWeather();
            } else {
                useFallbackLocation("Permission denied - showing default location");
            }
        }
    }
}
