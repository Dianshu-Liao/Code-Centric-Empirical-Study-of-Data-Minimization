package com.nearbyweather.app;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

/**
 * Retrofit API interface for Open-Meteo (free, no API key required).
 */
public interface WeatherApiService {

    @GET("v1/forecast")
    Call<WeatherResponse> getWeather(
            @Query("latitude")  double latitude,
            @Query("longitude") double longitude,
            @Query("current")   String current,
            @Query("daily")     String daily,
            @Query("timezone")  String timezone,
            @Query("forecast_days") int forecastDays
    );
}
