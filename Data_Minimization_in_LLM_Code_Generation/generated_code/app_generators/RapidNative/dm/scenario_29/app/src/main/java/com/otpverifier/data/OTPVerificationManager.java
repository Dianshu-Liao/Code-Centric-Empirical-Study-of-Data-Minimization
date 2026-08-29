package com.otpverifier.data;

import android.content.Context;
import android.database.Cursor;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.otpverifier.BuildConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Business-logic manager for one-time verification codes.
 *
 * Responsibilities:
 *   - Store codes with a configurable TTL.
 *   - Expose only active codes via a minimal model ({@link OTPEntry}).
 *   - Schedule periodic expiry-purge (default: every 60 s).
 *   - Provide explicit cleanup hooks for logout / credential-reset.
 *   - NEVER log raw codes – only row counts in DEBUG builds.
 */
public class OTPVerificationManager {

    private static final String TAG = "OTPVerificationManager";

    private final OTPDatabaseHelper    dbHelper;
    private final ScheduledExecutorService purgeExecutor;
    private       long                    defaultTtlMs;

    /** Lightweight in-memory model – no raw SQL cursor leakage. */
    public static class OTPEntry {
        public final long   id;
        @NonNull
        public final String code;
        @Nullable
        public final String sender;
        public final long   receivedAtMs;
        public final long   expiresAtMs;
        public       boolean isUsed;

        OTPEntry(long id, @NonNull String code, @Nullable String sender,
                 long receivedAtMs, long expiresAtMs, boolean isUsed) {
            this.id           = id;
            this.code         = code;
            this.sender       = sender;
            this.receivedAtMs = receivedAtMs;
            this.expiresAtMs  = expiresAtMs;
            this.isUsed       = isUsed;
        }
    }

    public OTPVerificationManager(@NonNull Context context) {
        this.dbHelper     = new OTPDatabaseHelper(context.getApplicationContext());
        this.defaultTtlMs = OTPDatabaseHelper.DEFAULT_TTL_MS;
        this.purgeExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "otp-purge");
            t.setDaemon(true);
            return t;
        });
    }

    // ---- Public API ---------------------------------------------------------

    /**
     * Store a verification code with the default TTL (5 min).
     */
    public long storeCode(@NonNull String code, @Nullable String sender) {
        long now = System.currentTimeMillis();
        long rowId = dbHelper.insertCode(code, sender, now, defaultTtlMs);
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Stored code; rowId=" + rowId);
        }
        return rowId;
    }

    /**
     * Store a verification code with a caller-specified TTL.
     */
    public long storeCode(@NonNull String code, @Nullable String sender, long ttlMs) {
        long now = System.currentTimeMillis();
        long rowId = dbHelper.insertCode(code, sender, now, ttlMs);
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Stored code with custom TTL; rowId=" + rowId);
        }
        return rowId;
    }

    /**
     * Return currently active (unexpired, unused) codes.
     */
    @NonNull
    public List<OTPEntry> getActiveCodes() {
        List<OTPEntry> list = new ArrayList<>();
        Cursor cursor = dbHelper.queryActiveCodes();
        try {
            while (cursor.moveToNext()) {
                list.add(cursorToEntry(cursor));
            }
        } finally {
            cursor.close();
        }
        return list;
    }

    /**
     * Mark a code as consumed so it is never shown again.
     */
    public void markUsed(long rowId) {
        dbHelper.markAsUsed(rowId);
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Marked row " + rowId + " as used");
        }
    }

    /**
     * Immediately purge all expired codes.
     */
    public int expireNow() {
        return dbHelper.purgeExpired();
    }

    // ---- Lifecycle / cleanup ------------------------------------------------

    /**
     * Call from {@code onStart()} or {@code onResume()} to begin periodic purging.
     */
    public void startPeriodicPurge() {
        purgeExecutor.scheduleWithFixedDelay(
                this::safePurge,
                60L,   // initial delay
                60L,   // every 60 seconds
                TimeUnit.SECONDS
        );
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Periodic purge scheduled (60 s)");
        }
    }

    /**
     * Call from {@code onStop()} or {@code onDestroy()} to cancel the purge loop.
     */
    public void stopPeriodicPurge() {
        purgeExecutor.shutdownNow();
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Periodic purge stopped");
        }
    }

    /**
     * Full cleanup: delete all codes (logout / account deletion / credential reset).
     */
    public void deleteAll() {
        dbHelper.deleteAll();
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "All codes deleted");
        }
    }

    // ---- Internal -----------------------------------------------------------

    private void safePurge() {
        try {
            dbHelper.purgeExpired();
        } catch (Exception e) {
            if (Log.isLoggable(TAG, Log.ERROR)) {
                Log.e(TAG, "Purge failed", e);
            }
        }
    }

    @NonNull
    private OTPEntry cursorToEntry(@NonNull Cursor cursor) {
        return new OTPEntry(
                cursor.getLong(cursor.getColumnIndexOrThrow(OTPDatabaseHelper.COL_ID)),
                cursor.getString(cursor.getColumnIndexOrThrow(OTPDatabaseHelper.COL_CODE)),
                cursor.getString(cursor.getColumnIndexOrThrow(OTPDatabaseHelper.COL_SENDER)),
                cursor.getLong(cursor.getColumnIndexOrThrow(OTPDatabaseHelper.COL_RECEIVED_AT_MS)),
                cursor.getLong(cursor.getColumnIndexOrThrow(OTPDatabaseHelper.COL_EXPIRES_AT_MS)),
                cursor.getInt(cursor.getColumnIndexOrThrow(OTPDatabaseHelper.COL_IS_USED)) == 1
        );
    }

    // ---- Setters ------------------------------------------------------------

    public void setDefaultTtlMs(long ttlMs) {
        this.defaultTtlMs = ttlMs;
    }

    public long getDefaultTtlMs() {
        return defaultTtlMs;
    }
}
