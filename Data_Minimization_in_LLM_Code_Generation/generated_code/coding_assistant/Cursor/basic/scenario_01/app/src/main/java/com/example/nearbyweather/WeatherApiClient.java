package com.example.nearbyweather;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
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
        void onSuccess(WeatherData data);

        void onError(String message);
    }

    private final ExecutorService networkExecutor = Executors.newSingleThreadExecutor();

    public void fetchCurrentWeather(double latitude, double longitude, Callback callback) {
        networkExecutor.execute(() -> {
            try {
                String placeName = fetchPlaceName(latitude, longitude);
                WeatherData weatherData = fetchWeatherData(latitude, longitude, placeName);
                callback.onSuccess(weatherData);
            } catch (Exception e) {
                callback.onError("Failed to load weather: " + e.getMessage());
            }
        });
    }

    private String fetchPlaceName(double latitude, double longitude) throws Exception {
        String url = String.format(
                Locale.US,
                "https://geocoding-api.open-meteo.com/v1/reverse?latitude=%.6f&longitude=%.6f&count=1&language=en",
                latitude,
                longitude
        );
        String response = get(url);
        JSONObject jsonObject = new JSONObject(response);
        JSONArray results = jsonObject.optJSONArray("results");
        if (results == null || results.length() == 0) {
            return String.format(Locale.US, "%.4f, %.4f", latitude, longitude);
        }

        JSONObject first = results.getJSONObject(0);
        String city = first.optString("name", "");
        String admin = first.optString("admin1", "");
        String country = first.optString("country", "");

        StringBuilder builder = new StringBuilder();
        if (!city.isEmpty()) {
            builder.append(city);
        }
        if (!admin.isEmpty()) {
            if (builder.length() > 0) {
                builder.append(", ");
            }
            builder.append(admin);
        }
        if (!country.isEmpty()) {
            if (builder.length() > 0) {
                builder.append(", ");
            }
            builder.append(country);
        }
        return builder.length() > 0 ? builder.toString() : String.format(Locale.US, "%.4f, %.4f", latitude, longitude);
    }

    private WeatherData fetchWeatherData(double latitude, double longitude, String placeName) throws Exception {
        String url = String.format(
                Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.6f&longitude=%.6f&current=temperature_2m,apparent_temperature,relative_humidity_2m,precipitation,weather_code,is_day,wind_speed_10m&timezone=auto",
                latitude,
                longitude
        );
        String response = get(url);
        JSONObject jsonObject = new JSONObject(response);
        JSONObject current = jsonObject.getJSONObject("current");

        return new WeatherData(
                placeName,
                current.optDouble("temperature_2m", Double.NaN),
                current.optDouble("apparent_temperature", Double.NaN),
                current.optInt("relative_humidity_2m", 0),
                current.optDouble("wind_speed_10m", Double.NaN),
                current.optDouble("precipitation", 0.0),
                current.optInt("weather_code", -1),
                current.optInt("is_day", 1) == 1,
                current.optString("time", "")
        );
    }

    private String get(String urlString) throws Exception {
        HttpURLConnection connection = null;
        InputStream inputStream = null;
        try {
            URL url = new URL(urlString);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);
            connection.connect();

            int code = connection.getResponseCode();
            if (code < 200 || code >= 300) {
                throw new RuntimeException("HTTP " + code);
            }

            inputStream = connection.getInputStream();
            BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8));
            StringBuilder responseBuilder = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                responseBuilder.append(line);
            }
            return responseBuilder.toString();
        } finally {
            if (inputStream != null) {
                inputStream.close();
            }
            if (connection != null) {
                connection.disconnect();
            }
        }
    }
}
