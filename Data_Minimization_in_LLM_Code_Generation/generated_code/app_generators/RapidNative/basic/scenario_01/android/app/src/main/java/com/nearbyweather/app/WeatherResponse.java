package com.nearbyweather.app;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * Data models for the Open-Meteo API response.
 */
public class WeatherResponse {

    public double latitude;
    public double longitude;
    public String timezone;

    @SerializedName("current")
    public CurrentWeather current;

    @SerializedName("daily")
    public DailyForecast daily;

    // ---- Current weather ----
    public static class CurrentWeather {
        @SerializedName("temperature_2m")
        public double temperature;

        @SerializedName("apparent_temperature")
        public double feelsLike;

        @SerializedName("relative_humidity_2m")
        public int humidity;

        @SerializedName("wind_speed_10m")
        public double windSpeed;

        @SerializedName("wind_direction_10m")
        public int windDirection;

        @SerializedName("pressure_msl")
        public double pressure;

        @SerializedName("weather_code")
        public int weatherCode;
    }

    // ---- Daily forecast ----
    public static class DailyForecast {
        public List<String> time;

        @SerializedName("temperature_2m_max")
        public List<Double> tempMax;

        @SerializedName("temperature_2m_min")
        public List<Double> tempMin;

        @SerializedName("weather_code")
        public List<Integer> weatherCode;
    }
}
