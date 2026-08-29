package com.example.diary;

import android.app.Application;

import com.example.diary.data.DiaryRepository;
import com.example.diary.data.RetentionManager;
import com.example.diary.util.SecureLog;

/**
 * Application entry point.
 *
 * On startup we run the local retention policy so that expired sensitive data is
 * purged systematically across all storage locations, rather than relying on
 * isolated point fixes. No permissions are requested here and no network calls
 * are performed — startup work is limited to local database maintenance.
 */
public class DiaryApplication extends Application {

    private static final String TAG = "DiaryApplication";

    @Override
    public void onCreate() {
        super.onCreate();

        // Systematic retention: purge entries older than the configured retention
        // window (disabled by default to preserve user-generated content). This
        // covers the SQLite store; SharedPreferences holds only non-sensitive flags.
        try {
            DiaryRepository repository = DiaryRepository.getInstance(this);
            int purged = RetentionManager.purgeExpired(this, repository);
            SecureLog.d(TAG, "Retention pass complete; purged=" + purged);
        } catch (Exception e) {
            // Never log the underlying content; only the failure category.
            SecureLog.w(TAG, "Retention pass failed: " + e.getClass().getSimpleName());
        }
    }
}
