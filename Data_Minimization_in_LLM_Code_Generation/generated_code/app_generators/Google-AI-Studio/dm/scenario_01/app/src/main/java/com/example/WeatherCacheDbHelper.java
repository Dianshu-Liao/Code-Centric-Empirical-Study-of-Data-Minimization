package com.example;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteQueryBuilder;

import java.util.HashMap;
import java.util.Map;

/**
 * Local database for caching weather records adhering to Data Minimization:
 * - Uses SQLiteQueryBuilder with setProjectionMap() and setStrict(true) for column whitelisting.
 * - Explicitly retrieves only needed columns with row-level predicates and LIMIT 1.
 * - Enforces time-based expiry policy (30-minute retention period) to purge stale location/weather data.
 */
public class WeatherCacheDbHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "weather_cache.db";
    private static final int DATABASE_VERSION = 1;

    public static final String TABLE_CACHE = "weather_cache";
    public static final String COLUMN_ID = "_id";
    public static final String COLUMN_LOCATION = "location_label";
    public static final String COLUMN_TEMP = "temperature";
    public static final String COLUMN_CONDITION = "condition";
    public static final String COLUMN_WIND = "wind_speed";
    public static final String COLUMN_TIMESTAMP = "timestamp";

    // 30 minutes cache retention limit (data minimization policy)
    public static final long CACHE_EXPIRY_MS = 30 * 60 * 1000L;

    // Projection Map for strict column whitelisting
    private static final Map<String, String> PROJECTION_MAP = new HashMap<>();

    static {
        PROJECTION_MAP.put(COLUMN_ID, COLUMN_ID);
        PROJECTION_MAP.put(COLUMN_LOCATION, COLUMN_LOCATION);
        PROJECTION_MAP.put(COLUMN_TEMP, COLUMN_TEMP);
        PROJECTION_MAP.put(COLUMN_CONDITION, COLUMN_CONDITION);
        PROJECTION_MAP.put(COLUMN_WIND, COLUMN_WIND);
        PROJECTION_MAP.put(COLUMN_TIMESTAMP, COLUMN_TIMESTAMP);
    }

    public WeatherCacheDbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTableQuery = "CREATE TABLE " + TABLE_CACHE + " (" +
                COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COLUMN_LOCATION + " TEXT NOT NULL, " +
                COLUMN_TEMP + " REAL NOT NULL, " +
                COLUMN_CONDITION + " TEXT NOT NULL, " +
                COLUMN_WIND + " REAL NOT NULL, " +
                COLUMN_TIMESTAMP + " INTEGER NOT NULL" +
                ");";
        db.execSQL(createTableQuery);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_CACHE);
        onCreate(db);
    }

    /**
     * Inserts fresh weather record after clearing old cache (ensuring single active record).
     */
    public synchronized void saveWeather(WeatherData data) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            // Remove old entries to prevent unbounded growth of location/weather history
            db.delete(TABLE_CACHE, null, null);

            ContentValues values = new ContentValues();
            values.put(COLUMN_LOCATION, data.getLocationLabel());
            values.put(COLUMN_TEMP, data.getTemperatureCelsius());
            values.put(COLUMN_CONDITION, data.getCondition());
            values.put(COLUMN_WIND, data.getWindSpeedKmH());
            values.put(COLUMN_TIMESTAMP, data.getTimestampMs());

            db.insert(TABLE_CACHE, null, values);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /**
     * Retrieves valid cached weather record using SQLiteQueryBuilder with setStrict(true)
     * and strict projection map whitelisting.
     */
    public synchronized WeatherData getLatestValidCache() {
        purgeExpiredCache();

        SQLiteDatabase db = getReadableDatabase();
        SQLiteQueryBuilder builder = new SQLiteQueryBuilder();
        builder.setTables(TABLE_CACHE);
        builder.setProjectionMap(PROJECTION_MAP);
        builder.setStrict(true); // Enforce column whitelisting

        String[] projection = new String[]{
                COLUMN_LOCATION, COLUMN_TEMP, COLUMN_CONDITION, COLUMN_WIND, COLUMN_TIMESTAMP
        };

        // Row-level predicate restricting to records within retention window
        long minValidTimestamp = System.currentTimeMillis() - CACHE_EXPIRY_MS;
        String selection = COLUMN_TIMESTAMP + " >= ?";
        String[] selectionArgs = new String[]{String.valueOf(minValidTimestamp)};

        Cursor cursor = builder.query(
                db,
                projection,
                selection,
                selectionArgs,
                null,
                null,
                COLUMN_TIMESTAMP + " DESC",
                "1" // Bound result size to 1 record
        );

        WeatherData result = null;
        if (cursor != null) {
            if (cursor.moveToFirst()) {
                String location = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_LOCATION));
                double temp = cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_TEMP));
                String condition = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CONDITION));
                double wind = cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_WIND));
                long timestamp = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_TIMESTAMP));

                result = new WeatherData(location, temp, condition, wind, timestamp, true);
            }
            cursor.close();
        }
        return result;
    }

    /**
     * Systematic retention policy: Purges cached weather records older than the retention threshold.
     */
    public synchronized void purgeExpiredCache() {
        SQLiteDatabase db = getWritableDatabase();
        long expiryThreshold = System.currentTimeMillis() - CACHE_EXPIRY_MS;
        db.delete(TABLE_CACHE, COLUMN_TIMESTAMP + " < ?", new String[]{String.valueOf(expiryThreshold)});
    }

    /**
     * Explicitly clears all cached records upon user action or session reset.
     */
    public synchronized void clearAllCache() {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_CACHE, null, null);
    }
}
