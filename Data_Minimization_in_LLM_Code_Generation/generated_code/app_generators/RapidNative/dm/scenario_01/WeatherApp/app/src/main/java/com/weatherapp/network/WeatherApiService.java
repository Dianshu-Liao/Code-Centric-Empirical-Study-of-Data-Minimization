package com.weatherapp.network;

import android.location.Location;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.weatherapp.BuildConfig;
import com.weatherapp.model.WeatherData;
import com.weatherapp.util.LogUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Minimal HTTP client for the OpenWeatherMap Current Weather API.
 *
 * - Only the lat, lon, and units parameters are transmitted.
 * - No user identifiers, device IDs, or PII are included in requests.
 * - The API key is injected at build time via BuildConfig — never hardcoded.
 * - Responses are parsed into a minimal domain model, discarding unused fields.
 */
public final class WeatherApiService {

    private static final String TAG = "WeatherApi";
    private static final String BASE_URL = BuildConfig.WEATHER_API_BASE_URL;
    private static final int CONNECT_TIMEOUT_MS = 10_000;
    private static final int READ_TIMEOUT_MS = 10_000;
    private static final int HTTP_OK = 200;

    /**
     * Fetches current weather for the given location.
     * Must be called from a background thread.
     *
     * @param location The device location (lat/lon only — no altitude or provider info used)
     * @return Parsed WeatherData or null on failure
     */
    @Nullable
    @WorkerThread
    public WeatherData fetchCurrentWeather(@NonNull Location location) {
        HttpURLConnection connection = null;
        try {
            String apiKey = BuildConfig.WEATHER_API_KEY;
            if (apiKey == null || apiKey.isEmpty()) {
                LogUtils.e(TAG, "API key not configured");
                return null;
            }

            // Build URL with ONLY the required parameters (lat, lon, units, appid)
            String urlStr = BASE_URL + "weather"
                    + "?lat=" + location.getLatitude()
                    + "&lon=" + location.getLongitude()
                    + "&units=metric"
                    + "&appid=" + URLEncoder.encode(apiKey, "UTF-8");

            LogUtils.d(TAG, "Fetching weather data");

            URL url = new URL(urlStr);
            connection = (HttpURLConnection) url.openConnection();
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);
            connection.setRequestMethod("GET");
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("User-Agent", "WeatherApp/1.0");

            int responseCode = connection.getResponseCode();
            if (responseCode != HTTP_OK) {
                LogUtils.w(TAG, "API returned HTTP " + responseCode);
                return null;
            }

            String json = readResponse(connection);
            if (json == null) return null;

            return parseWeatherResponse(json, location);

        } catch (Exception e) {
            LogUtils.e(TAG, "Weather fetch failed", e);
            return null;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /**
     * Reads the entire response body into a String.
     */
    @Nullable
    private String readResponse(@NonNull HttpURLConnection connection) {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            return sb.toString();
        } catch (Exception e) {
            LogUtils.e(TAG, "Failed to read response", e);
            return null;
        }
    }

    /**
     * Parses the OpenWeatherMap JSON response into a minimal WeatherData object.
     * Only extracts the fields the UI actually displays — discards everything else.
     */
    @NonNull
    private WeatherData parseWeatherResponse(@NonNull String json,
                                             @NonNull Location location) throws Exception {
        JSONObject root = new JSONObject(json);

        // Extract only the fields we display
        String cityName = root.optString("name", null);

        JSONArray weatherArray = root.optJSONArray("weather");
        String description = null;
        if (weatherArray != null && weatherArray.length() > 0) {
            description = weatherArray.getJSONObject(0).optString("description", null);
        }

        JSONObject main = root.getJSONObject("main");
        double temperature = main.optDouble("temp", Double.NaN);
        double feelsLike = main.optDouble("feels_like", Double.NaN);
        int humidity = main.optInt("humidity", -1);
        int pressure = main.optInt("pressure", -1);

        JSONObject wind = root.optJSONObject("wind");
        double windSpeed = wind != null ? wind.optDouble("speed", Double.NaN) : Double.NaN;

        return new WeatherData.Builder()
                .cityName(cityName)
                .description(description)
                .temperature(temperature)
                .feelsLike(feelsLike)
                .humidity(humidity)
                .windSpeed(windSpeed)
                .pressure(pressure)
                .timestamp(System.currentTimeMillis())
                .build();
    }
}
