package com.example;

public class NearbyStation {
    private String id;
    private String name;
    private double distanceKm;
    private double latitude;
    private double longitude;
    private WeatherInfo weatherInfo;

    public NearbyStation(String id, String name, double distanceKm, double latitude, double longitude, WeatherInfo weatherInfo) {
        this.id = id;
        this.name = name;
        this.distanceKm = distanceKm;
        this.latitude = latitude;
        this.longitude = longitude;
        this.weatherInfo = weatherInfo;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public double getDistanceKm() { return distanceKm; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public WeatherInfo getWeatherInfo() { return weatherInfo; }
}
