package com.example.scenario16notes;

import android.app.Application;

import com.example.scenario16notes.util.RetentionManager;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class NotesApplication extends Application {
    private final ExecutorService startupExecutor = Executors.newSingleThreadExecutor();

    @Override
    public void onCreate() {
        super.onCreate();
        startupExecutor.execute(() -> RetentionManager.cleanupExpiredNotes(getApplicationContext()));
    }
}
