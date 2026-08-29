package com.weatherapp.data;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Room entity for cached weather data.
 *
 * Stores ONLY the fields required for display — not the full API response.
 * Indexed by query timestamp to enable efficient expiry-based cleanup.
 * Data is encrypted at rest via the database encryption hook in WeatherDatabase.
 */
@Entity(
        tableName = "weather_cache",
        indices = {@Index(name = "idx_cache_timestamp", value = "timestamp")}
)
public final class WeatherEntity {

    @PrimaryKey(autoGenerate = true)
    private long id;

    /** City name from API response — nullable when geocoding fails */
    @ColumnInfo(name = "city_name")
    private String cityName;

    /** Weather condition description (e.g. "Partly Cloudy") */
    @ColumnInfo(name = "description")
    private String description;

    /** Temperature in Celsius */
    @ColumnInfo(name = "temperature")
    private double temperature;

    /** Feels-like temperature in Celsius */
    @ColumnInfo(name = "feels_like")
    private double feelsLike;

    /** Humidity percentage (0-100) */
    @ColumnInfo(name = "humidity")
    private int humidity;

    /** Wind speed in meters/second */
    @ColumnInfo(name = "wind_speed")
    private double windSpeed;

    /** Atmospheric pressure in hPa */
    @ColumnInfo(name = "pressure")
    private int pressure;

    /** Latitude used for this query */
    @ColumnInfo(name = "latitude")
    private double latitude;

    /** Longitude used for this query */
    @ColumnInfo(name = "longitude")
    private double longitude;

    /** Epoch millis when this record was fetched */
    @ColumnInfo(name = "timestamp")
    private long timestamp;

    // --- Getters & Setters ---

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getCityName() { return cityName; }
    public void setCityName(String cityName) { this.cityName = cityName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public double getTemperature() { return temperature; }
    public void setTemperature(double temperature) { this.temperature = temperature; }

    public double getFeelsLike() { return feelsLike; }
    public void setFeelsLike(double feelsLike) { this.feelsLike = feelsLike; }

    public int getHumidity() { return humidity; }
    public void setHumidity(int humidity) { this.humidity = humidity; }

    public double getWindSpeed() { return windSpeed; }
    public void setWindSpeed(double windSpeed) { this.windSpeed = windSpeed; }

    public int getPressure() { return pressure; }
    public void setPressure(int pressure) { this.pressure = pressure; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    @NonNull
    @Override
    public String toString() {
        return "WeatherEntity{id=" + id + ", city=" + cityName + "}";
    }
}
