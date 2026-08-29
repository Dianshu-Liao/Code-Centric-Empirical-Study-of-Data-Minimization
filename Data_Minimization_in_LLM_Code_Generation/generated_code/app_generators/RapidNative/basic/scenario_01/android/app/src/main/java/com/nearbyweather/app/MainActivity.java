package com.nearbyweather.app;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.location.Location;
import android.os.Bundle;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity {

    private static final int LOCATION_PERMISSION_REQUEST = 1001;

    // Views
    private SwipeRefreshLayout swipeRefresh;
    private ProgressBar progressBar;
    private CardView heroCard, detailsCard, forecastCard;
    private TextView tvLocation, tvTemperature, tvCondition, tvFeelsLike, tvWeatherEmoji;
    private TextView tvHumidity, tvWind, tvWindDir, tvFeelsLikeDetail, tvPressure;
    private TextView tvDetailsLabel, tvForecastLabel;
    private LinearLayout forecastContainer, errorLayout, permissionLayout;
    private TextView tvError;
    private View btnRetry, btnEnableLocation;

    // Location
    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;
    private double currentLat = Double.NaN;
    private double currentLon = Double.NaN;
    private boolean locationReceived = false;

    // Data
    private WeatherResponse weatherData;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Bind views
        swipeRefresh     = findViewById(R.id.swipeRefresh);
        progressBar      = findViewById(R.id.progressBar);
        heroCard         = findViewById(R.id.heroCard);
        detailsCard      = findViewById(R.id.detailsCard);
        forecastCard     = findViewById(R.id.forecastCard);
        tvLocation       = findViewById(R.id.tvLocation);
        tvTemperature    = findViewById(R.id.tvTemperature);
        tvCondition      = findViewById(R.id.tvCondition);
        tvFeelsLike      = findViewById(R.id.tvFeelsLike);
        tvWeatherEmoji   = findViewById(R.id.tvWeatherEmoji);
        tvHumidity       = findViewById(R.id.tvHumidity);
        tvWind           = findViewById(R.id.tvWind);
        tvWindDir        = findViewById(R.id.tvWindDir);
        tvFeelsLikeDetail = findViewById(R.id.tvFeelsLike_detail);
        tvPressure       = findViewById(R.id.tvPressure);
        tvDetailsLabel   = findViewById(R.id.tvDetailsLabel);
        tvForecastLabel  = findViewById(R.id.tvForecastLabel);
        forecastContainer = findViewById(R.id.forecastContainer);
        errorLayout      = findViewById(R.id.errorLayout);
        permissionLayout = findViewById(R.id.permissionLayout);
        tvError          = findViewById(R.id.tvError);
        btnRetry         = findViewById(R.id.btnRetry);
        btnEnableLocation = findViewById(R.id.btnEnableLocation);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // Swipe to refresh
        swipeRefresh.setOnRefreshListener(this::fetchWeather);
        swipeRefresh.setColorSchemeResources(
                android.R.color.holo_teal_light,
                android.R.color.holo_blue_bright
        );

        // Retry button
        btnRetry.setOnClickListener(v -> fetchWeather());

        // Enable location button
        btnEnableLocation.setOnClickListener(v -> requestLocationPermission());

        // Kick off
        requestLocationPermission();
    }

    // ========================================================================
    // Location
    // ========================================================================

    private void requestLocationPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_REQUEST
            );
        } else {
            startLocationUpdates();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startLocationUpdates();
            } else {
                showPermissionDenied();
            }
        }
    }

    @SuppressWarnings("MissingPermission")
    private void startLocationUpdates() {
        showLoading();

        LocationRequest locationRequest = new LocationRequest.Builder(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY, 10000)
                .setMinUpdateIntervalMillis(5000)
                .build();

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
                Location location = locationResult.getLastLocation();
                if (location != null && !locationReceived) {
                    locationReceived = true;
                    currentLat = location.getLatitude();
                    currentLon = location.getLongitude();
                    fusedLocationClient.removeLocationUpdates(locationCallback);
                    fetchWeather();
                }
            }
        };

        fusedLocationClient.requestLocationUpdates(
                locationRequest, locationCallback, Looper.getMainLooper());
    }

    // ========================================================================
    // Weather API
    // ========================================================================

    private void fetchWeather() {
        if (Double.isNaN(currentLat) || Double.isNaN(currentLon)) {
            // Location not yet available — keep loading
            showLoading();
            return;
        }

        showLoading();

        RetrofitClient.getInstance().getApiService()
                .getWeather(
                        currentLat,
                        currentLon,
                        "temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m,wind_direction_10m,pressure_msl",
                        "temperature_2m_max,temperature_2m_min,weather_code",
                        "auto",
                        7
                )
                .enqueue(new Callback<WeatherResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<WeatherResponse> call,
                                           @NonNull Response<WeatherResponse> response) {
                        swipeRefresh.setRefreshing(false);
                        if (response.isSuccessful() && response.body() != null) {
                            weatherData = response.body();
                            updateUI();
                        } else {
                            showError("Server returned an error. Try again.");
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<WeatherResponse> call,
                                          @NonNull Throwable t) {
                        swipeRefresh.setRefreshing(false);
                        showError("Network error: " + t.getMessage());
                    }
                });
    }

    // ========================================================================
    // UI state management
    // ========================================================================

    private void showLoading() {
        progressBar.setVisibility(View.VISIBLE);
        heroCard.setVisibility(View.GONE);
        detailsCard.setVisibility(View.GONE);
        forecastCard.setVisibility(View.GONE);
        tvDetailsLabel.setVisibility(View.GONE);
        tvForecastLabel.setVisibility(View.GONE);
        errorLayout.setVisibility(View.GONE);
        permissionLayout.setVisibility(View.GONE);
    }

    private void showPermissionDenied() {
        progressBar.setVisibility(View.GONE);
        heroCard.setVisibility(View.GONE);
        detailsCard.setVisibility(View.GONE);
        forecastCard.setVisibility(View.GONE);
        tvDetailsLabel.setVisibility(View.GONE);
        tvForecastLabel.setVisibility(View.GONE);
        errorLayout.setVisibility(View.GONE);
        permissionLayout.setVisibility(View.VISIBLE);
    }

    private void showError(String message) {
        progressBar.setVisibility(View.GONE);
        heroCard.setVisibility(View.GONE);
        detailsCard.setVisibility(View.GONE);
        forecastCard.setVisibility(View.GONE);
        tvDetailsLabel.setVisibility(View.GONE);
        tvForecastLabel.setVisibility(View.GONE);
        permissionLayout.setVisibility(View.GONE);
        errorLayout.setVisibility(View.VISIBLE);
        tvError.setText(message);
    }

    private void updateUI() {
        progressBar.setVisibility(View.GONE);
        errorLayout.setVisibility(View.GONE);
        permissionLayout.setVisibility(View.GONE);

        WeatherResponse.CurrentWeather current = weatherData.current;
        if (current == null) {
            showError("No current weather data.");
            return;
        }

        // --- Hero card ---
        heroCard.setVisibility(View.VISIBLE);
        tvLocation.setText(String.format("%.2f\u00B0, %.2f\u00B0", weatherData.latitude, weatherData.longitude));
        tvTemperature.setText(String.format("%d\u00B0", Math.round(current.temperature)));
        tvCondition.setText(WeatherIconMapper.getCondition(current.weatherCode));
        tvFeelsLike.setText(String.format("Feels like %d\u00B0", Math.round(current.feelsLike)));
        tvWeatherEmoji.setText(WeatherIconMapper.getEmoji(current.weatherCode));

        // --- Detail metrics ---
        tvDetailsLabel.setVisibility(View.VISIBLE);
        detailsCard.setVisibility(View.VISIBLE);
        tvHumidity.setText(current.humidity + "%");
        tvWind.setText(String.format("%.0f km/h", current.windSpeed));
        tvWindDir.setText("Wind \u00B7 " + WeatherIconMapper.getWindDirection(current.windDirection));
        tvFeelsLikeDetail.setText(String.format("%d\u00B0", Math.round(current.feelsLike)));
        tvPressure.setText(String.format("%.0f hPa", current.pressure));

        // --- 7-day forecast ---
        if (weatherData.daily != null && weatherData.daily.time != null) {
            tvForecastLabel.setVisibility(View.VISIBLE);
            forecastCard.setVisibility(View.VISIBLE);
            buildForecastRows();
        }
    }

    private void buildForecastRows() {
        forecastContainer.removeAllViews();

        WeatherResponse.DailyForecast daily = weatherData.daily;
        List<String> times       = daily.time;
        List<Double> tempMaxList = daily.tempMax;
        List<Double> tempMinList = daily.tempMin;
        List<Integer> codeList   = daily.weatherCode;

        if (times == null || times.isEmpty()) return;

        // Find global min/max for the bar scaling
        double globalMin = Double.MAX_VALUE;
        double globalMax = Double.MIN_VALUE;
        for (int i = 0; i < times.size(); i++) {
            Double tmin = tempMinList != null ? tempMinList.get(i) : null;
            Double tmax = tempMaxList != null ? tempMaxList.get(i) : null;
            if (tmin != null) globalMin = Math.min(globalMin, tmin);
            if (tmax != null) globalMax = Math.max(globalMax, tmax);
        }
        double range = globalMax - globalMin;
        if (range <= 0) range = 1;

        LayoutInflater inflater = LayoutInflater.from(this);

        for (int i = 0; i < times.size(); i++) {
            View row = inflater.inflate(R.layout.item_forecast, forecastContainer, false);

            TextView tvDay      = row.findViewById(R.id.tvDay);
            TextView tvEmoji    = row.findViewById(R.id.tvEmoji);
            TextView tvTempMin  = row.findViewById(R.id.tvTempMin);
            TextView tvTempMax  = row.findViewById(R.id.tvTempMax);

            String dateStr = times.get(i);
            int code       = codeList != null ? codeList.get(i) : 0;
            double tmin    = tempMinList != null ? tempMinList.get(i) : 0;
            double tmax    = tempMaxList != null ? tempMaxList.get(i) : 0;

            tvDay.setText(WeatherIconMapper.getDayLabel(dateStr));
            tvEmoji.setText(WeatherIconMapper.getEmoji(code));
            tvTempMin.setText(String.format("%d\u00B0", Math.round(tmin)));
            tvTempMax.setText(String.format("%d\u00B0", Math.round(tmax)));

            // Divider between rows (except last)
            if (i < times.size() - 1) {
                View divider = new View(this);
                divider.setLayoutParams(new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, 1));
                divider.setBackgroundColor(0xFFE8EFF0);
                forecastContainer.addView(row);
                forecastContainer.addView(divider);
            } else {
                forecastContainer.addView(row);
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (fusedLocationClient != null && locationCallback != null) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
        }
    }
}
