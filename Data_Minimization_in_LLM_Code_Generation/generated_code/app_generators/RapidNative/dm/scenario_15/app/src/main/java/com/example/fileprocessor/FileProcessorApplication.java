package com.example.fileprocessor;

import android.app.Application;

public class FileProcessorApplication extends Application {

    private static FileProcessorApplication instance;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
    }

    public static FileProcessorApplication getInstance() {
        return instance;
    }
}
