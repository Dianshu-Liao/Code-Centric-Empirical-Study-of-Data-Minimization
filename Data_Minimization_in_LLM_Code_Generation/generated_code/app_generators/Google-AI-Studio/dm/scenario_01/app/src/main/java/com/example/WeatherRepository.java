package com.example;

import android.content.Context;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Repository responsible for fetching nearby weather telemetry:
 * Data Minimization Compliance:
 * 1. Coarse Coordinate Truncation: Rounds latitude and longitude to 2 decimal places (~1.1km grid precision),
 *    preventing accurate high-precision tracking payload transmission.
 * 2. Transmits only minimal strictly required attributes to backend endpoint.
 * 3. Uses short-lived HttpURLConnection sessions with no persistent authorization cookies.
 */
public class WeatherRepository {

    public interface WeatherCallback {
        void onSuccess(WeatherData weatherData);
        void onError(String errorMessage);
    }

    private final WeatherCacheDbHelper cacheDbHelper;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();

    public WeatherRepository(Context context) {
        this.cacheDbHelper = new WeatherCacheDbHelper(context.getApplicationContext());
    }

    public void fetchNearbyWeather(double latitude, double longitude, WeatherCallback callback) {
        // First check if a fresh valid cache exists within retention policy
        WeatherData cachedData = cacheDbHelper.getLatestValidCache();
        if (cachedData != null) {
            AppLogger.d("Returning valid time-bounded cached weather data.");
            callback.onSuccess(cachedData);
            return;
        }

        executorService.execute(() -> {
            try {
                // Data Minimization: Round coordinates to 2 decimal places (coarse grid ~1.1km resolution)
                double roundedLat = Math.round(latitude * 100.0) / 100.0;
                double roundedLng = Math.round(longitude * 100.0) / 100.0;

                // Minimal Open-Meteo REST request URL containing strictly required parameters
                String urlString = String.format(Locale.US,
                        "https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f&current_weather=true",
                        roundedLat, roundedLng);

                AppLogger.d("Initiating minimal weather request to endpoint");

                URL url = new URL(urlString);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(8000);
                connection.setReadTimeout(8000);

                int responseCode = connection.getResponseCode();
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                    StringBuilder response = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                    reader.close();

                    JSONObject jsonResponse = new JSONObject(response.toString());
                    if (jsonResponse.has("current_weather")) {
                        JSONObject currentWeather = jsonResponse.getJSONObject("current_weather");
                        double temp = currentWeather.optDouble("temperature", 0.0);
                        double windSpeed = currentWeather.optDouble("windspeed", 0.0);
                        int weatherCode = currentWeather.optInt("weathercode", 0);

                        String condition = interpretWeatherCode(weatherCode);
                        String locationLabel = String.format(Locale.US, "Grid (%.2f°, %.2f°)", roundedLat, roundedLng);

                        WeatherData freshData = new WeatherData(
                                locationLabel,
                                temp,
                                condition,
                                windSpeed,
                                System.currentTimeMillis(),
                                false
                        );

                        // Save to time-bounded cache according to retention policy
                        cacheDbHelper.saveWeather(freshData);

                        callback.onSuccess(freshData);
                    } else {
                        callback.onError("Invalid weather payload structure.");
                    }
                } else {
                    callback.onError("Server returned status code: " + responseCode);
                }
                connection.disconnect();

            } catch (Exception e) {
                AppLogger.e("Error fetching weather data", e);
                // Fallback to cache if available even if expired, or return error
                WeatherData fallback = cacheDbHelper.getLatestValidCache();
                if (fallback != null) {
                    callback.onSuccess(fallback);
                } else {
                    callback.onError("Unable to fetch weather. Check network connectivity.");
                }
            }
        });
    }

    public void clearCache() {
        cacheDbHelper.clearAllCache();
    }

    private String interpretWeatherCode(int code) {
        if (code == 0) return "Clear Sky";
        if (code >= 1 && code <= 3) return "Partly Cloudy";
        if (code >= 45 && code <= 48) return "Foggy";
        if (code >= 51 && code <= 67) return "Rainy / Drizzle";
        if (code >= 71 && code <= 77) return "Snowy";
        if (code >= 80 && code <= 82) return "Rain Showers";
        if (code >= 95) return "Thunderstorm";
        return "Mild / Overcast";
    }
}
