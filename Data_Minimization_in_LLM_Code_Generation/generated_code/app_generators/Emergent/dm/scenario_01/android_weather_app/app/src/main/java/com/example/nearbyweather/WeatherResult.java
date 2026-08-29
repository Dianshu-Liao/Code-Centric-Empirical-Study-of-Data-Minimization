package com.example.nearbyweather;

/**
 * Immutable value object holding only the weather fields the UI actually renders.
 * No location coordinates or identifiers are retained here - transmitting or
 * caching only the strictly required attributes (data minimization).
 */
final class WeatherResult {

    final double temperatureC;
    final double windSpeedKmh;
    final String description;

    WeatherResult(double temperatureC, double windSpeedKmh, String description) {
        this.temperatureC = temperatureC;
        this.windSpeedKmh = windSpeedKmh;
        this.description = description;
    }
}
