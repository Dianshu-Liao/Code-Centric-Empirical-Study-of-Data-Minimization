package com.example.scenario16notes.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteQueryBuilder;
import android.util.Log;

import com.example.scenario16notes.BuildConfig;
import com.example.scenario16notes.security.CryptoManager;

import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NotesRepository {
    private static final String TAG = "NotesRepository";
    private static final int DEFAULT_QUERY_LIMIT = 200;

    public static final String SETTINGS_PREFS = "app_settings";
    public static final String KEY_RETENTION_DAYS = "retention_days";
    public static final int DEFAULT_RETENTION_DAYS = 30;

    private static final String[] LIST_PROJECTION = {
            NotesContract.NotesTable._ID,
            NotesContract.NotesTable.COLUMN_TITLE,
            NotesContract.NotesTable.COLUMN_UPDATED_AT,
            NotesContract.NotesTable.COLUMN_EXPIRES_AT
    };

    private static final String[] DETAIL_PROJECTION = {
            NotesContract.NotesTable._ID,
            NotesContract.NotesTable.COLUMN_TITLE,
            NotesContract.NotesTable.COLUMN_CONTENT_CIPHER,
            NotesContract.NotesTable.COLUMN_CONTENT_IV,
            NotesContract.NotesTable.COLUMN_UPDATED_AT,
            NotesContract.NotesTable.COLUMN_EXPIRES_AT
    };

    private static final Map<String, String> PROJECTION_MAP = buildProjectionMap();

    private final NotesDbHelper dbHelper;
    private final CryptoManager cryptoManager;

    public NotesRepository(Context context) {
        this.dbHelper = new NotesDbHelper(context.getApplicationContext());
        this.cryptoManager = new CryptoManager();
    }

    public List<Note> getActiveNotes(int limit) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(NotesContract.NotesTable.TABLE_NAME);
        qb.setProjectionMap(PROJECTION_MAP);
        qb.setStrict(true);

        long now = System.currentTimeMillis();
        Cursor cursor = qb.query(
                db,
                LIST_PROJECTION,
                NotesContract.NotesTable.COLUMN_EXPIRES_AT + " > ?",
                new String[]{String.valueOf(now)},
                null,
                null,
                NotesContract.NotesTable.COLUMN_UPDATED_AT + " DESC",
                String.valueOf(Math.max(1, limit))
        );

        List<Note> notes = new ArrayList<>();
        if (cursor == null) {
            return notes;
        }

        try {
            int idIndex = cursor.getColumnIndexOrThrow(NotesContract.NotesTable._ID);
            int titleIndex = cursor.getColumnIndexOrThrow(NotesContract.NotesTable.COLUMN_TITLE);
            int updatedAtIndex = cursor.getColumnIndexOrThrow(NotesContract.NotesTable.COLUMN_UPDATED_AT);
            int expiresAtIndex = cursor.getColumnIndexOrThrow(NotesContract.NotesTable.COLUMN_EXPIRES_AT);

            while (cursor.moveToNext()) {
                notes.add(new Note(
                        cursor.getLong(idIndex),
                        cursor.getString(titleIndex),
                        "",
                        cursor.getLong(updatedAtIndex),
                        cursor.getLong(expiresAtIndex)
                ));
            }
            return notes;
        } finally {
            cursor.close();
        }
    }

    public List<Note> getActiveNotes() {
        return getActiveNotes(DEFAULT_QUERY_LIMIT);
    }

    public Note getNoteById(long noteId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(NotesContract.NotesTable.TABLE_NAME);
        qb.setProjectionMap(PROJECTION_MAP);
        qb.setStrict(true);

        long now = System.currentTimeMillis();
        Cursor cursor = qb.query(
                db,
                DETAIL_PROJECTION,
                NotesContract.NotesTable._ID + " = ? AND " + NotesContract.NotesTable.COLUMN_EXPIRES_AT + " > ?",
                new String[]{String.valueOf(noteId), String.valueOf(now)},
                null,
                null,
                null,
                "1"
        );

        if (cursor == null) {
            return null;
        }

        try {
            if (!cursor.moveToFirst()) {
                return null;
            }

            int idIndex = cursor.getColumnIndexOrThrow(NotesContract.NotesTable._ID);
            int titleIndex = cursor.getColumnIndexOrThrow(NotesContract.NotesTable.COLUMN_TITLE);
            int cipherIndex = cursor.getColumnIndexOrThrow(NotesContract.NotesTable.COLUMN_CONTENT_CIPHER);
            int ivIndex = cursor.getColumnIndexOrThrow(NotesContract.NotesTable.COLUMN_CONTENT_IV);
            int updatedAtIndex = cursor.getColumnIndexOrThrow(NotesContract.NotesTable.COLUMN_UPDATED_AT);
            int expiresAtIndex = cursor.getColumnIndexOrThrow(NotesContract.NotesTable.COLUMN_EXPIRES_AT);

            byte[] cipher = cursor.getBlob(cipherIndex);
            byte[] iv = cursor.getBlob(ivIndex);
            String plainText = cryptoManager.decrypt(cipher, iv);

            return new Note(
                    cursor.getLong(idIndex),
                    cursor.getString(titleIndex),
                    plainText,
                    cursor.getLong(updatedAtIndex),
                    cursor.getLong(expiresAtIndex)
            );
        } catch (GeneralSecurityException e) {
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Failed to decrypt note payload", e);
            }
            return null;
        } finally {
            cursor.close();
        }
    }

    public long insertNote(String title, String plainContent, int retentionDays) {
        long now = System.currentTimeMillis();
        long expiresAt = now + (Math.max(1, retentionDays) * 24L * 60L * 60L * 1000L);

        try {
            CryptoManager.EncryptResult encrypted = cryptoManager.encrypt(plainContent);
            ContentValues values = new ContentValues();
            values.put(NotesContract.NotesTable.COLUMN_TITLE, title.trim());
            values.put(NotesContract.NotesTable.COLUMN_CONTENT_CIPHER, encrypted.getCipherText());
            values.put(NotesContract.NotesTable.COLUMN_CONTENT_IV, encrypted.getIv());
            values.put(NotesContract.NotesTable.COLUMN_UPDATED_AT, now);
            values.put(NotesContract.NotesTable.COLUMN_EXPIRES_AT, expiresAt);
            return dbHelper.getWritableDatabase().insertOrThrow(NotesContract.NotesTable.TABLE_NAME, null, values);
        } catch (GeneralSecurityException e) {
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Failed to encrypt note payload", e);
            }
            return -1;
        }
    }

    public boolean updateNote(long noteId, String title, String plainContent, int retentionDays) {
        long now = System.currentTimeMillis();
        long expiresAt = now + (Math.max(1, retentionDays) * 24L * 60L * 60L * 1000L);

        try {
            CryptoManager.EncryptResult encrypted = cryptoManager.encrypt(plainContent);
            ContentValues values = new ContentValues();
            values.put(NotesContract.NotesTable.COLUMN_TITLE, title.trim());
            values.put(NotesContract.NotesTable.COLUMN_CONTENT_CIPHER, encrypted.getCipherText());
            values.put(NotesContract.NotesTable.COLUMN_CONTENT_IV, encrypted.getIv());
            values.put(NotesContract.NotesTable.COLUMN_UPDATED_AT, now);
            values.put(NotesContract.NotesTable.COLUMN_EXPIRES_AT, expiresAt);
            int rows = dbHelper.getWritableDatabase().update(
                    NotesContract.NotesTable.TABLE_NAME,
                    values,
                    NotesContract.NotesTable._ID + " = ?",
                    new String[]{String.valueOf(noteId)}
            );
            return rows == 1;
        } catch (GeneralSecurityException e) {
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Failed to encrypt note payload", e);
            }
            return false;
        }
    }

    public boolean deleteNote(long noteId) {
        int rows = dbHelper.getWritableDatabase().delete(
                NotesContract.NotesTable.TABLE_NAME,
                NotesContract.NotesTable._ID + " = ?",
                new String[]{String.valueOf(noteId)}
        );
        return rows == 1;
    }

    public int deleteExpired(long nowMillis) {
        return dbHelper.getWritableDatabase().delete(
                NotesContract.NotesTable.TABLE_NAME,
                NotesContract.NotesTable.COLUMN_EXPIRES_AT + " <= ?",
                new String[]{String.valueOf(nowMillis)}
        );
    }

    private static Map<String, String> buildProjectionMap() {
        Map<String, String> map = new HashMap<>();
        map.put(NotesContract.NotesTable._ID, NotesContract.NotesTable._ID);
        map.put(NotesContract.NotesTable.COLUMN_TITLE, NotesContract.NotesTable.COLUMN_TITLE);
        map.put(NotesContract.NotesTable.COLUMN_CONTENT_CIPHER, NotesContract.NotesTable.COLUMN_CONTENT_CIPHER);
        map.put(NotesContract.NotesTable.COLUMN_CONTENT_IV, NotesContract.NotesTable.COLUMN_CONTENT_IV);
        map.put(NotesContract.NotesTable.COLUMN_UPDATED_AT, NotesContract.NotesTable.COLUMN_UPDATED_AT);
        map.put(NotesContract.NotesTable.COLUMN_EXPIRES_AT, NotesContract.NotesTable.COLUMN_EXPIRES_AT);
        return map;
    }
}
