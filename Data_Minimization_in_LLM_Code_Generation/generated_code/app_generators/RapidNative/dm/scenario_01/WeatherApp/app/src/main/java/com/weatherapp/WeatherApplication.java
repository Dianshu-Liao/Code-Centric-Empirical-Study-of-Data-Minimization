package com.weatherapp;

import android.app.Application;

import androidx.work.Configuration;
import androidx.work.WorkManager;

import com.weatherapp.util.LogUtils;

public class WeatherApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        Configuration config = new Configuration.Builder()
                .setMinimumLoggingLevel(
                        BuildConfig.LOG_ENABLED
                                ? android.util.Log.INFO
                                : android.util.Log.WARN)
                .build();

        WorkManager.initialize(this, config);

        LogUtils.d("WeatherApp", "Application initialized");
    }
}
