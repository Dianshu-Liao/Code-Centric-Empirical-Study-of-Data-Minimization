package com.example.nearbyweather;

public class WeatherData {
    public final String locationName;
    public final double temperatureC;
    public final double feelsLikeC;
    public final int humidityPercent;
    public final double windSpeedKmh;
    public final double precipitationMm;
    public final int weatherCode;
    public final boolean isDay;
    public final String observedTime;

    public WeatherData(
            String locationName,
            double temperatureC,
            double feelsLikeC,
            int humidityPercent,
            double windSpeedKmh,
            double precipitationMm,
            int weatherCode,
            boolean isDay,
            String observedTime
    ) {
        this.locationName = locationName;
        this.temperatureC = temperatureC;
        this.feelsLikeC = feelsLikeC;
        this.humidityPercent = humidityPercent;
        this.windSpeedKmh = windSpeedKmh;
        this.precipitationMm = precipitationMm;
        this.weatherCode = weatherCode;
        this.isDay = isDay;
        this.observedTime = observedTime;
    }

    public static String describeWeatherCode(int code) {
        switch (code) {
            case 0:
                return "Clear sky";
            case 1:
            case 2:
            case 3:
                return "Partly cloudy";
            case 45:
            case 48:
                return "Foggy";
            case 51:
            case 53:
            case 55:
                return "Drizzle";
            case 61:
            case 63:
            case 65:
                return "Rain";
            case 71:
            case 73:
            case 75:
                return "Snow";
            case 80:
            case 81:
            case 82:
                return "Rain showers";
            case 95:
            case 96:
            case 99:
                return "Thunderstorm";
            default:
                return "Unknown";
        }
    }
}
