package com.weatherapp.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * In-memory domain model for weather data.
 * Contains only the subset of API fields the UI actually displays —
 * following data minimization principles.
 */
public final class WeatherData {

    @Nullable private final String cityName;
    @Nullable private final String description;
    private final double temperature;
    private final double feelsLike;
    private final int humidity;
    private final double windSpeed;
    private final int pressure;
    private final long timestamp;

    private WeatherData(Builder builder) {
        this.cityName = builder.cityName;
        this.description = builder.description;
        this.temperature = builder.temperature;
        this.feelsLike = builder.feelsLike;
        this.humidity = builder.humidity;
        this.windSpeed = builder.windSpeed;
        this.pressure = builder.pressure;
        this.timestamp = builder.timestamp;
    }

    @Nullable public String getCityName() { return cityName; }
    @Nullable public String getDescription() { return description; }
    public double getTemperature() { return temperature; }
    public double getFeelsLike() { return feelsLike; }
    public int getHumidity() { return humidity; }
    public double getWindSpeed() { return windSpeed; }
    public int getPressure() { return pressure; }
    public long getTimestamp() { return timestamp; }

    @NonNull
    @Override
    public String toString() {
        return "WeatherData{city=" + cityName + ", temp=" + temperature + "}";
    }

    public static final class Builder {
        private String cityName;
        private String description;
        private double temperature;
        private double feelsLike;
        private int humidity;
        private double windSpeed;
        private int pressure;
        private long timestamp = System.currentTimeMillis();

        public Builder cityName(String cityName) {
            this.cityName = cityName;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder temperature(double temperature) {
            this.temperature = temperature;
            return this;
        }

        public Builder feelsLike(double feelsLike) {
            this.feelsLike = feelsLike;
            return this;
        }

        public Builder humidity(int humidity) {
            this.humidity = humidity;
            return this;
        }

        public Builder windSpeed(double windSpeed) {
            this.windSpeed = windSpeed;
            return this;
        }

        public Builder pressure(int pressure) {
            this.pressure = pressure;
            return this;
        }

        public Builder timestamp(long timestamp) {
            this.timestamp = timestamp;
            return this;
        }

        public WeatherData build() {
            return new WeatherData(this);
        }
    }
}
