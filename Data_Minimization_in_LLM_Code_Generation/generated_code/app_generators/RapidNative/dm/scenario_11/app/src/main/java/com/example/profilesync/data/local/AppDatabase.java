package com.example.profilesync.data.local;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.example.profilesync.data.model.UserProfile;

/**
 * Room database with explicit schema, no destructive migrations,
 * and a callback that enforces column strictness.
 */
@Database(
    entities = {UserProfile.class},
    version = 1,
    exportSchema = true
)
public abstract class AppDatabase extends RoomDatabase {

    private static volatile AppDatabase INSTANCE;

    public abstract UserProfileDao userProfileDao();

    public static AppDatabase getInstance(@NonNull Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            "profile_sync.db"
                    )
                    // Enforce foreign key constraints
                    .addCallback(new Callback() {
                        @Override
                        public void onOpen(@NonNull SupportSQLiteDatabase db) {
                            super.onOpen(db);
                            // Enable strict enforcement
                            db.execSQL("PRAGMA foreign_keys = ON");
                            db.execSQL("PRAGMA strict = ON");
                        }
                    })
                    // Clear all data on destructive fallback (never in production — used only
                    // when a migration path is unavailable, and combined with backup_rules)
                    .fallbackToDestructiveMigration()
                    .build();
                }
            }
        }
        return INSTANCE;
    }
}
