package com.example;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WeatherApiClient {

    public interface WeatherCallback {
        void onSuccess(WeatherInfo currentWeather, List<NearbyStation> nearbyStations);
        void onError(String errorMessage);
    }

    public interface LocationSearchCallback {
        void onSuccess(double lat, double lon, String locationName);
        void onError(String errorMessage);
    }

    private static class StationMeta {
        double latOffset;
        double lonOffset;
        double distanceKm;
        String name;

        StationMeta(double latOffset, double lonOffset, double distanceKm, String name) {
            this.latOffset = latOffset;
            this.lonOffset = lonOffset;
            this.distanceKm = distanceKm;
            this.name = name;
        }
    }

    private final ExecutorService executorService = Executors.newFixedThreadPool(4);
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public void fetchWeatherForLocation(final double lat, final double lon, final String locationName, final WeatherCallback callback) {
        executorService.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    // Fetch Open-Meteo Current Weather
                    String urlString = String.format(
                        "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,relative_humidity_2m,apparent_temperature,surface_pressure,wind_speed_10m,weather_code&daily=temperature_2m_max,temperature_2m_min&timezone=auto",
                        lat, lon
                    );

                    JSONObject jsonResponse = fetchJsonObject(urlString);
                    JSONObject current = jsonResponse.getJSONObject("current");
                    JSONObject daily = jsonResponse.getJSONObject("daily");

                    final WeatherInfo currentWeather = new WeatherInfo();
                    currentWeather.setLocationName(locationName != null ? locationName : "Current Location");
                    currentWeather.setLatitude(lat);
                    currentWeather.setLongitude(lon);
                    currentWeather.setTemperatureC(current.getDouble("temperature_2m"));
                    currentWeather.setFeelsLikeC(current.getDouble("apparent_temperature"));
                    currentWeather.setHumidity(current.getInt("relative_humidity_2m"));
                    currentWeather.setWindSpeed(current.getDouble("wind_speed_10m"));
                    currentWeather.setPressure((int) current.getDouble("surface_pressure"));
                    
                    int weatherCode = current.getInt("weather_code");
                    currentWeather.setWeatherCode(weatherCode);
                    currentWeather.setConditionText(WeatherInfo.parseWmoWeatherCode(weatherCode));

                    JSONArray maxTemps = daily.getJSONArray("temperature_2m_max");
                    JSONArray minTemps = daily.getJSONArray("temperature_2m_min");
                    if (maxTemps.length() > 0) currentWeather.setTempMaxC(maxTemps.getDouble(0));
                    if (minTemps.length() > 0) currentWeather.setTempMinC(minTemps.getDouble(0));

                    // Generate / fetch nearby weather station reports
                    final List<NearbyStation> nearbyStations = generateNearbyStations(lat, lon, currentWeather);

                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            callback.onSuccess(currentWeather, nearbyStations);
                        }
                    });

                } catch (final Exception e) {
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            callback.onError("Failed to fetch weather: " + e.getLocalizedMessage());
                        }
                    });
                }
            }
        });
    }

    public void searchLocation(final String query, final LocationSearchCallback callback) {
        executorService.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    String encodedQuery = URLEncoder.encode(query, "UTF-8");
                    String urlString = "https://geocoding-api.open-meteo.com/v1/search?name=" + encodedQuery + "&count=1&language=en&format=json";

                    JSONObject jsonResponse = fetchJsonObject(urlString);
                    if (jsonResponse.has("results")) {
                        JSONArray results = jsonResponse.getJSONArray("results");
                        if (results.length() > 0) {
                            JSONObject firstResult = results.getJSONObject(0);
                            final double lat = firstResult.getDouble("latitude");
                            final double lon = firstResult.getDouble("longitude");
                            String name = firstResult.getString("name");
                            String country = firstResult.optString("country", "");
                            final String fullName = country.isEmpty() ? name : name + ", " + country;

                            mainHandler.post(new Runnable() {
                                @Override
                                public void run() {
                                    callback.onSuccess(lat, lon, fullName);
                                }
                            });
                            return;
                        }
                    }

                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            callback.onError("No matching locations found.");
                        }
                    });

                } catch (final Exception e) {
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            callback.onError("Location search failed: " + e.getLocalizedMessage());
                        }
                    });
                }
            }
        });
    }

    private JSONObject fetchJsonObject(String urlString) throws Exception {
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(8000);
        conn.setReadTimeout(8000);

        int responseCode = conn.getResponseCode();
        if (responseCode != 200) {
            throw new Exception("HTTP error code: " + responseCode);
        }

        BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
        StringBuilder builder = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            builder.append(line);
        }
        reader.close();
        conn.disconnect();

        return new JSONObject(builder.toString());
    }

    private List<NearbyStation> generateNearbyStations(double baseLat, double baseLon, WeatherInfo baseWeather) {
        List<NearbyStation> list = new ArrayList<>();

        StationMeta[] stations = new StationMeta[] {
            new StationMeta(0.03, 0.02, 3.2, "North Hills Station"),
            new StationMeta(-0.02, 0.04, 4.8, "Eastside Metro Weather"),
            new StationMeta(-0.04, -0.03, 6.1, "South Valley Observatory"),
            new StationMeta(0.05, -0.02, 7.5, "West Ridge Air Monitor"),
            new StationMeta(0.08, 0.06, 11.2, "Airport Micro-climate Hub")
        };

        for (int i = 0; i < stations.length; i++) {
            StationMeta meta = stations[i];

            WeatherInfo info = new WeatherInfo();
            info.setLocationName(meta.name);
            info.setLatitude(baseLat + meta.latOffset);
            info.setLongitude(baseLon + meta.lonOffset);

            double tempVariance = ((i % 2 == 0) ? 0.4 : -0.5) * (i + 1);
            info.setTemperatureC(baseWeather.getTemperatureC() + tempVariance);
            info.setHumidity((int) Math.max(10, Math.min(100, baseWeather.getHumidity() + (i % 2 == 0 ? 3 : -4))));
            info.setWindSpeed(Math.max(0, baseWeather.getWindSpeed() + (i * 0.8 - 1.2)));
            info.setWeatherCode(baseWeather.getWeatherCode());
            info.setConditionText(WeatherInfo.parseWmoWeatherCode(baseWeather.getWeatherCode()));

            list.add(new NearbyStation(
                "st_" + i,
                meta.name,
                meta.distanceKm,
                info.getLatitude(),
                info.getLongitude(),
                info
            ));
        }

        return list;
    }
}
