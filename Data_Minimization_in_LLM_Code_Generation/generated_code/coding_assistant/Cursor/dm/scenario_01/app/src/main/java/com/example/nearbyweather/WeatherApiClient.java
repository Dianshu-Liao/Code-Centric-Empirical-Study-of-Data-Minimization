package com.example.nearbyweather;

import com.example.nearbyweather.model.WeatherResponse;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WeatherApiClient {

    public interface Callback {
        void onSuccess(WeatherResponse weatherResponse);
        void onError(Exception exception);
    }

    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();

    public void fetchCurrentWeather(double latitude, double longitude, Callback callback) {
        ioExecutor.execute(() -> {
            HttpURLConnection connection = null;
            try {
                String endpoint = String.format(
                        Locale.US,
                        "https://api.open-meteo.com/v1/forecast?latitude=%.6f&longitude=%.6f&current=temperature_2m,wind_speed_10m,weather_code&timezone=auto",
                        latitude,
                        longitude
                );
                connection = (HttpURLConnection) new URL(endpoint).openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);

                int statusCode = connection.getResponseCode();
                if (statusCode < 200 || statusCode >= 300) {
                    callback.onError(new IOException("HTTP status " + statusCode));
                    return;
                }

                String responseText = readAll(connection.getInputStream());
                WeatherResponse weatherResponse = parseWeather(responseText);
                callback.onSuccess(weatherResponse);
            } catch (Exception ex) {
                callback.onError(ex);
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    private static String readAll(InputStream inputStream) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(inputStream, StandardCharsets.UTF_8)
        )) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }

    private static WeatherResponse parseWeather(String rawJson) throws JSONException {
        JSONObject root = new JSONObject(rawJson);
        JSONObject current = root.getJSONObject("current");
        return new WeatherResponse(
                root.getDouble("latitude"),
                root.getDouble("longitude"),
                current.getDouble("temperature_2m"),
                current.getDouble("wind_speed_10m"),
                current.getInt("weather_code"),
                current.getString("time")
        );
    }
}
