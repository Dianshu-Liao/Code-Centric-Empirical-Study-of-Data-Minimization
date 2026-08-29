package com.example.nearbyweather;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.net.ssl.HttpsURLConnection;

/**
 * Fetches current weather from the Open-Meteo API.
 *
 * Data-minimization choices:
 *  - Open-Meteo is keyless, so NO credentials, tokens, or long-lived secrets are
 *    stored, embedded, or transmitted.
 *  - Coordinates are ROUNDED to ~1 km (2 decimal places) before leaving the
 *    device, reducing location PII precision in the outbound URL to only what the
 *    "nearby weather" feature needs.
 *  - The request asks for exactly the three fields the UI renders - no bundling
 *    of unrelated attributes.
 *  - All traffic is over HTTPS.
 */
final class WeatherRepository {

    interface Callback {
        void onSuccess(WeatherResult result);
        void onError();
    }

    private static final String ENDPOINT = "https://api.open-meteo.com/v1/forecast";
    private static final int TIMEOUT_MS = 12_000;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    void fetch(final double latitude, final double longitude, final Callback callback) {
        executor.execute(() -> {
            HttpsURLConnection connection = null;
            try {
                // Round to 2 decimals to minimise transmitted location precision.
                double lat = Math.round(latitude * 100.0) / 100.0;
                double lon = Math.round(longitude * 100.0) / 100.0;

                String query = String.format(Locale.US,
                        "?latitude=%.2f&longitude=%.2f"
                                + "&current=temperature_2m,weather_code,wind_speed_10m"
                                + "&wind_speed_unit=kmh&timezone=auto",
                        lat, lon);

                URL url = new URL(ENDPOINT + query);
                connection = (HttpsURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(TIMEOUT_MS);
                connection.setReadTimeout(TIMEOUT_MS);

                int code = connection.getResponseCode();
                if (code != HttpURLConnection.HTTP_OK) {
                    Logger.w("Weather request failed with HTTP " + code);
                    post(() -> callback.onError());
                    return;
                }

                String body = read(connection);
                JSONObject current = new JSONObject(body).getJSONObject("current");

                double temp = current.getDouble("temperature_2m");
                double wind = current.getDouble("wind_speed_10m");
                int weatherCode = current.getInt("weather_code");

                WeatherResult result = new WeatherResult(
                        temp, wind, WeatherCodes.describe(weatherCode));

                post(() -> callback.onSuccess(result));
            } catch (Exception e) {
                Logger.w("Weather request errored");
                post(() -> callback.onError());
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    void shutdown() {
        executor.shutdownNow();
    }

    private void post(Runnable r) {
        mainHandler.post(r);
    }

    private String read(HttpsURLConnection connection) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }
}
