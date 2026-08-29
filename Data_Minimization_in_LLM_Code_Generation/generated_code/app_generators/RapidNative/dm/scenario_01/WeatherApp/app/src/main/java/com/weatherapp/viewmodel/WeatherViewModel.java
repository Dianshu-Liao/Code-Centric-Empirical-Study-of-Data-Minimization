package com.weatherapp.viewmodel;

import android.app.Application;
import android.location.Location;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.weatherapp.data.WeatherDao;
import com.weatherapp.data.WeatherDatabase;
import com.weatherapp.data.WeatherEntity;
import com.weatherapp.location.LocationHelper;
import com.weatherapp.model.WeatherData;
import com.weatherapp.network.WeatherApiService;
import com.weatherapp.util.LogUtils;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * ViewModel for the main weather screen.
 *
 * Exposes:
 * - LiveData<WeatherEntity> from the local cache (always up-to-date)
 * - Loading/error state for the UI
 *
 * Location is requested ONLY via user-triggered refreshWeather() — never automatically.
 */
public class WeatherViewModel extends AndroidViewModel {

    private static final String TAG = "WeatherVM";
    private static final long CACHE_EXPIRY_MS = 30 * 60 * 1000L; // 30 minutes

    private final WeatherDao weatherDao;
    private final WeatherApiService apiService;
    private final LocationHelper locationHelper;
    private final ExecutorService executor;

    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>(null);
    private final LiveData<WeatherEntity> latestWeather;

    public WeatherViewModel(@NonNull Application application) {
        super(application);
        WeatherDatabase db = WeatherDatabase.getInstance(application);
        this.weatherDao = db.weatherDao();
        this.apiService = new WeatherApiService();
        this.locationHelper = new LocationHelper(application);
        this.executor = Executors.newSingleThreadExecutor();

        long expiryThreshold = System.currentTimeMillis() - CACHE_EXPIRY_MS;
        this.latestWeather = weatherDao.getLatestValid(expiryThreshold);
    }

    /** Observable loading state. */
    public LiveData<Boolean> isLoading() {
        return isLoading;
    }

    /** Observable error message. Cleared on successful load. */
    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    /** Observable cached weather data. */
    public LiveData<WeatherEntity> getLatestWeather() {
        return latestWeather;
    }

    /**
     * Refreshes weather data.
     * MUST be called from a user-initiated action (button press).
     * Flow: check location → fetch from API → cache → update LiveData.
     */
    public void refreshWeather() {
        if (Boolean.TRUE.equals(isLoading.getValue())) {
            return; // Already loading
        }

        // Check if location services are enabled
        if (!locationHelper.isLocationEnabled()) {
            errorMessage.postValue("Location services are disabled. Please enable them in Settings.");
            return;
        }

        isLoading.postValue(true);
        errorMessage.postValue(null);

        locationHelper.getCurrentLocation(new LocationHelper.LocationCallback() {
            @Override
            public void onLocationResult(@NonNull Location location) {
                LogUtils.d(TAG, "Location received, fetching weather");
                executor.execute(() -> fetchAndCache(location));
            }

            @Override
            public void onLocationUnavailable(@NonNull String reason) {
                LogUtils.w(TAG, "Location unavailable: " + reason);
                isLoading.postValue(false);
                errorMessage.postValue("Could not determine your location. " + reason);
            }
        });
    }

    /**
     * Fetches weather from the API and caches it locally.
     * Runs on a background executor.
     */
    private void fetchAndCache(@NonNull Location location) {
        try {
            WeatherData data = apiService.fetchCurrentWeather(location);

            if (data == null) {
                isLoading.postValue(false);
                errorMessage.postValue("Unable to fetch weather data. Please check your connection.");
                return;
            }

            // Write to local cache
            WeatherEntity entity = new WeatherEntity();
            entity.setCityName(data.getCityName());
            entity.setDescription(data.getDescription());
            entity.setTemperature(data.getTemperature());
            entity.setFeelsLike(data.getFeelsLike());
            entity.setHumidity(data.getHumidity());
            entity.setWindSpeed(data.getWindSpeed());
            entity.setPressure(data.getPressure());
            entity.setLatitude(location.getLatitude());
            entity.setLongitude(location.getLongitude());
            entity.setTimestamp(data.getTimestamp());

            weatherDao.insert(entity);
            LogUtils.d(TAG, "Weather data cached");

            isLoading.postValue(false);
            errorMessage.postValue(null);

        } catch (Exception e) {
            LogUtils.e(TAG, "Error fetching weather", e);
            isLoading.postValue(false);
            errorMessage.postValue("An unexpected error occurred.");
        }
    }

    /**
     * Clears the error state (called when user dismisses error).
     */
    public void clearError() {
        errorMessage.postValue(null);
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        executor.shutdownNow();
    }
}
