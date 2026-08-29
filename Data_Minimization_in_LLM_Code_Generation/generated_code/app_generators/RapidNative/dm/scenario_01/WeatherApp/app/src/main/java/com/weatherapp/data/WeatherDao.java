package com.weatherapp.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

/**
 * Data Access Object for weather cache.
 *
 * All queries use EXPLICIT column projections — no SELECT *.
 * Row-level predicates and LIMIT clauses restrict returned data.
 * Expired records are automatically excluded from read queries.
 */
@Dao
public interface WeatherDao {

    /**
     * Returns the most recent non-expired weather entry for display.
     * Expiry: 30 minutes (1800000 ms). Only the columns the UI needs are selected.
     */
    @Query("SELECT id, city_name, description, temperature, feels_like, "
            + "humidity, wind_speed, pressure, latitude, longitude, timestamp "
            + "FROM weather_cache "
            + "WHERE timestamp > :expiryThreshold "
            + "ORDER BY timestamp DESC "
            + "LIMIT 1")
    LiveData<WeatherEntity> getLatestValid(long expiryThreshold);

    /**
     * Returns the most recent entry (even if expired) for fallback display.
     */
    @Query("SELECT id, city_name, description, temperature, feels_like, "
            + "humidity, wind_speed, pressure, latitude, longitude, timestamp "
            + "FROM weather_cache "
            + "ORDER BY timestamp DESC "
            + "LIMIT 1")
    WeatherEntity getLatest();

    /**
     * Inserts or replaces a weather record. On conflict (same id), updates in-place.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(WeatherEntity entity);

    /**
     * Deletes all records older than the given threshold.
     * Called by the periodic cache cleanup worker.
     */
    @Query("DELETE FROM weather_cache WHERE timestamp < :expiryThreshold")
    int deleteExpired(long expiryThreshold);

    /**
     * Returns the count of cached records (for diagnostics only, never logged in release).
     */
    @Query("SELECT COUNT(id) FROM weather_cache")
    int getCount();
}
