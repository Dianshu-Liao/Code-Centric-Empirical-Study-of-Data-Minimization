package com.example.financedashboard.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.financedashboard.security.SessionCrypto;

public final class SessionRepository {

    private final AppDbHelper dbHelper;
    private final SessionCrypto crypto;

    // Column whitelist (data minimization)
    private static final String[] PROJECTION = new String[] {
            DbContract.Sessions._ID,
            DbContract.Sessions.COL_TOKEN_ENC,
            DbContract.Sessions.COL_TOKEN_IV,
            DbContract.Sessions.COL_CREATED_AT,
            DbContract.Sessions.COL_EXPIRES_AT
    };

    public SessionRepository(@NonNull Context context, @NonNull SessionCrypto crypto) {
        this.dbHelper = new AppDbHelper(context.getApplicationContext());
        this.crypto = crypto;
    }

    public void saveSession(@NonNull Session session) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            // Keep only one session row: delete all then insert.
            db.delete(DbContract.Sessions.TABLE, null, null);

            SessionCrypto.EncryptedBlob enc = crypto.encrypt(session.token);

            ContentValues cv = new ContentValues();
            cv.put(DbContract.Sessions.COL_TOKEN_ENC, enc.ciphertext);
            cv.put(DbContract.Sessions.COL_TOKEN_IV, enc.iv);
            cv.put(DbContract.Sessions.COL_CREATED_AT, session.createdAtMillis);
            cv.put(DbContract.Sessions.COL_EXPIRES_AT, session.expiresAtMillis);

            db.insertOrThrow(DbContract.Sessions.TABLE, null, cv);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    @Nullable
    public Session getSessionIfValid() {
        purgeExpiredSessions();

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        long now = System.currentTimeMillis();

        // Explicit projection + selection to restrict rows + LIMIT 1.
        String selection = DbContract.Sessions.COL_EXPIRES_AT + " > ?";
        String[] selectionArgs = new String[] { String.valueOf(now) };

        Cursor c = db.query(
                DbContract.Sessions.TABLE,
                PROJECTION,
                selection,
                selectionArgs,
                null,
                null,
                DbContract.Sessions._ID + " DESC",
                "1"
        );

        try {
            if (!c.moveToFirst()) return null;

            int idxId = c.getColumnIndexOrThrow(DbContract.Sessions._ID);
            int idxEnc = c.getColumnIndexOrThrow(DbContract.Sessions.COL_TOKEN_ENC);
            int idxIv = c.getColumnIndexOrThrow(DbContract.Sessions.COL_TOKEN_IV);
            int idxCreated = c.getColumnIndexOrThrow(DbContract.Sessions.COL_CREATED_AT);
            int idxExpires = c.getColumnIndexOrThrow(DbContract.Sessions.COL_EXPIRES_AT);

            long id = c.getLong(idxId);
            byte[] tokenEnc = c.getBlob(idxEnc);
            byte[] tokenIv = c.getBlob(idxIv);
            long created = c.getLong(idxCreated);
            long expires = c.getLong(idxExpires);

            String token = crypto.decrypt(new SessionCrypto.EncryptedBlob(tokenEnc, tokenIv));
            return new Session(id, token, created, expires);
        } finally {
            c.close();
        }
    }

    public void purgeExpiredSessions() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        String where = DbContract.Sessions.COL_EXPIRES_AT + " <= ?";
        String[] args = new String[] { String.valueOf(now) };
        db.delete(DbContract.Sessions.TABLE, where, args);
    }

    public void clearAllSessions() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(DbContract.Sessions.TABLE, null, null);
        crypto.deleteKey();
    }
}
