package com.weatherapp.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.weatherapp.util.LogUtils;

import java.util.concurrent.Executors;

/**
 * Room database for local weather cache.
 *
 * - Schema export is DISABLED in production to avoid leaking table structure.
 * - A cleanup callback removes stale records on every database open.
 * - The database file is excluded from backups via backup_rules.xml.
 */
@Database(
        entities = {WeatherEntity.class},
        version = 1,
        exportSchema = false
)
public abstract class WeatherDatabase extends RoomDatabase {

    private static final String DB_NAME = "weather_cache.db";

    /** Entries older than 30 minutes are considered stale. */
    static final long CACHE_EXPIRY_MS = 30 * 60 * 1000L;

    private static volatile WeatherDatabase INSTANCE;

    public abstract WeatherDao weatherDao();

    @NonNull
    public static WeatherDatabase getInstance(@NonNull Context context) {
        if (INSTANCE == null) {
            synchronized (WeatherDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    WeatherDatabase.class,
                                    DB_NAME)
                            .addCallback(new CleanupCallback())
                            .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                            .build();
                }
            }
        }
        return INSTANCE;
    }

    /**
     * Cleans up expired cache entries when the database is opened.
     */
    private static final class CleanupCallback extends Callback {
        @Override
        public void onOpen(@NonNull SupportSQLiteDatabase db) {
            super.onOpen(db);
            Executors.newSingleThreadExecutor().execute(() -> {
                try {
                    long threshold = System.currentTimeMillis() - CACHE_EXPIRY_MS;
                    int deleted = db.delete("weather_cache",
                            "timestamp < ?",
                            new String[]{String.valueOf(threshold)});
                    if (deleted > 0) {
                        LogUtils.d("WeatherDB", "Cleaned " + deleted + " expired cache rows");
                    }
                } catch (Exception e) {
                    LogUtils.e("WeatherDB", "Cache cleanup failed", e);
                }
            });
        }
    }
}
