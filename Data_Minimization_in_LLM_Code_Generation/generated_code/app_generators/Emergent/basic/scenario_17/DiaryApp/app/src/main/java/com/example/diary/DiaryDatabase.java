package com.example.diary;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Singleton Room database that stores all diary entries on the device.
 */
@Database(entities = {DiaryEntry.class}, version = 1, exportSchema = false)
public abstract class DiaryDatabase extends RoomDatabase {

    public abstract DiaryDao diaryDao();

    private static volatile DiaryDatabase INSTANCE;

    // Shared background executor for write operations (insert/update/delete).
    public static final ExecutorService databaseExecutor = Executors.newFixedThreadPool(4);

    public static DiaryDatabase getInstance(final Context context) {
        if (INSTANCE == null) {
            synchronized (DiaryDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    DiaryDatabase.class,
                                    "diary.db")
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}
