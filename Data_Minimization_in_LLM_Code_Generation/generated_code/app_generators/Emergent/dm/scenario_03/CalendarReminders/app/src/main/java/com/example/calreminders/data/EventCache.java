package com.example.calreminders.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteQueryBuilder;

import com.example.calreminders.crypto.CryptoManager;
import com.example.calreminders.model.CalendarEvent;
import com.example.calreminders.util.SecureLog;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Encrypted, self-expiring local cache of upcoming events.
 *
 * Data-minimization / security choices:
 *   - Sensitive fields (title, location) are encrypted at rest with AES-GCM via
 *     {@link CryptoManager}; keys live in the AndroidKeyStore.
 *   - Time-based expiry: every row stores {@code cached_at}; rows older than
 *     {@link #RETENTION_MS} are purged before every read/write.
 *   - Reads use {@link SQLiteQueryBuilder} with {@code setStrict(true)} and a
 *     {@code setProjectionMap()} column whitelist, an explicit projection, a
 *     row-level selection predicate, and a {@code LIMIT}.
 *   - {@link #clearAll()} performs a full cleanup (rows + key) for logout /
 *     reset / account-deletion style events.
 */
public final class EventCache extends SQLiteOpenHelper {

    private static final String DB_NAME = "events_cache.db";
    private static final int DB_VERSION = 1;

    private static final String TABLE = "events";
    private static final String COL_ID = "_id";
    private static final String COL_EVENT_ID = "event_id";
    private static final String COL_TITLE = "title_enc";
    private static final String COL_LOCATION = "location_enc";
    private static final String COL_BEGIN = "begin_ts";
    private static final String COL_END = "end_ts";
    private static final String COL_CACHED_AT = "cached_at";

    // Cached entries live for 24h, then are considered stale and removed.
    private static final long RETENTION_MS = 24L * 60L * 60L * 1000L;

    // Column whitelist enforced by SQLiteQueryBuilder.setProjectionMap().
    private static final Map<String, String> PROJECTION_MAP = new HashMap<>();

    static {
        PROJECTION_MAP.put(COL_EVENT_ID, COL_EVENT_ID);
        PROJECTION_MAP.put(COL_TITLE, COL_TITLE);
        PROJECTION_MAP.put(COL_LOCATION, COL_LOCATION);
        PROJECTION_MAP.put(COL_BEGIN, COL_BEGIN);
        PROJECTION_MAP.put(COL_END, COL_END);
    }

    public EventCache(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_EVENT_ID + " INTEGER NOT NULL, "
                + COL_TITLE + " BLOB NOT NULL, "
                + COL_LOCATION + " BLOB, "
                + COL_BEGIN + " INTEGER NOT NULL, "
                + COL_END + " INTEGER NOT NULL, "
                + COL_CACHED_AT + " INTEGER NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE);
        onCreate(db);
    }

    /** Replaces the cache with a freshly imported, encrypted event list. */
    public void replaceAll(List<CalendarEvent> events) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(TABLE, null, null);
            long now = System.currentTimeMillis();
            for (CalendarEvent event : events) {
                ContentValues values = new ContentValues();
                values.put(COL_EVENT_ID, event.getEventId());
                values.put(COL_TITLE, CryptoManager.encrypt(event.getTitle()));
                if (event.getLocation() != null) {
                    values.put(COL_LOCATION, CryptoManager.encrypt(event.getLocation()));
                }
                values.put(COL_BEGIN, event.getBegin());
                values.put(COL_END, event.getEnd());
                values.put(COL_CACHED_AT, now);
                db.insert(TABLE, null, values);
            }
            db.setTransactionSuccessful();
        } catch (Exception e) {
            SecureLog.e("Failed to write encrypted cache", e);
        } finally {
            db.endTransaction();
        }
        purgeExpired();
    }

    /** Returns cached upcoming events, decrypting sensitive fields on the fly. */
    public List<CalendarEvent> queryUpcoming(int limit) {
        purgeExpired();

        List<CalendarEvent> events = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();

        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(TABLE);
        qb.setStrict(true);                 // reject unsafe / unexpected tokens
        qb.setProjectionMap(PROJECTION_MAP); // column whitelist

        String[] projection = {COL_EVENT_ID, COL_TITLE, COL_LOCATION, COL_BEGIN, COL_END};
        String selection = COL_BEGIN + " >= ?";
        String[] selectionArgs = {String.valueOf(System.currentTimeMillis())};

        try (Cursor cursor = qb.query(db, projection, selection, selectionArgs,
                null, null, COL_BEGIN + " ASC", String.valueOf(limit))) {

            int idxEventId = cursor.getColumnIndexOrThrow(COL_EVENT_ID);
            int idxTitle = cursor.getColumnIndexOrThrow(COL_TITLE);
            int idxLocation = cursor.getColumnIndexOrThrow(COL_LOCATION);
            int idxBegin = cursor.getColumnIndexOrThrow(COL_BEGIN);
            int idxEnd = cursor.getColumnIndexOrThrow(COL_END);

            while (cursor.moveToNext()) {
                long eventId = cursor.getLong(idxEventId);
                String title = CryptoManager.decrypt(cursor.getBlob(idxTitle));
                String location = cursor.isNull(idxLocation)
                        ? null : CryptoManager.decrypt(cursor.getBlob(idxLocation));
                long begin = cursor.getLong(idxBegin);
                long end = cursor.getLong(idxEnd);
                events.add(new CalendarEvent(eventId, title, begin, end, location));
            }
        } catch (Exception e) {
            SecureLog.e("Failed to read encrypted cache", e);
        }
        return events;
    }

    /** Deletes stale rows past the retention window. */
    public void purgeExpired() {
        try {
            long cutoff = System.currentTimeMillis() - RETENTION_MS;
            SQLiteDatabase db = getWritableDatabase();
            db.delete(TABLE, COL_CACHED_AT + " < ?", new String[]{String.valueOf(cutoff)});
        } catch (Exception e) {
            SecureLog.e("Failed to purge expired cache rows", e);
        }
    }

    /**
     * Full local cleanup: wipes all cached rows and invalidates the encryption
     * key. Intended for logout / reset / account-deletion flows so no sensitive
     * data survives.
     */
    public void clearAll() {
        try {
            getWritableDatabase().delete(TABLE, null, null);
            CryptoManager.deleteKey();
        } catch (Exception e) {
            SecureLog.e("Failed to clear cache", e);
        }
    }
}
