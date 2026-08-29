package com.financedashboard.model;

import android.database.Cursor;

import com.financedashboard.data.FinanceContract.SessionEntry;

/**
 * Immutable session model with time-based expiry.
 * The token field holds an encrypted value; decryption is handled at the DAO layer.
 */
public class Session {

    public final long id;
    public final String encryptedToken;
    public final long createdAt;
    public final long expiresAt;
    public final String deviceInfo;
    public final boolean isActive;

    private Session(long id, String encryptedToken, long createdAt,
                    long expiresAt, String deviceInfo, boolean isActive) {
        this.id = id;
        this.encryptedToken = encryptedToken;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.deviceInfo = deviceInfo;
        this.isActive = isActive;
    }

    public static Session fromCursor(Cursor cursor) {
        int idIdx = cursor.getColumnIndexOrThrow(SessionEntry.COLUMN_ID);
        int tokIdx = cursor.getColumnIndexOrThrow(SessionEntry.COLUMN_TOKEN);
        int caIdx = cursor.getColumnIndexOrThrow(SessionEntry.COLUMN_CREATED_AT);
        int eaIdx = cursor.getColumnIndexOrThrow(SessionEntry.COLUMN_EXPIRES_AT);
        int activeIdx = cursor.getColumnIndexOrThrow(SessionEntry.COLUMN_IS_ACTIVE);

        long id = cursor.getLong(idIdx);
        String token = cursor.getString(tokIdx);
        long createdAt = cursor.getLong(caIdx);
        long expiresAt = cursor.getLong(eaIdx);
        boolean isActive = cursor.getInt(activeIdx) == 1;

        int diIdx = cursor.getColumnIndex(SessionEntry.COLUMN_DEVICE_INFO);
        String deviceInfo = diIdx >= 0 ? cursor.getString(diIdx) : null;

        return new Session(id, token, createdAt, expiresAt, deviceInfo, isActive);
    }

    public boolean isExpired() {
        return System.currentTimeMillis() > expiresAt;
    }
}
