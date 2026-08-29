package com.example.nearbyweather;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Short-lived, encrypted-at-rest cache for the last weather lookup.
 *
 * Data-minimization / secure-storage choices:
 *  - Backed by {@link EncryptedSharedPreferences} using an AES-256-GCM
 *    (authenticated encryption) scheme whose master key lives in the
 *    hardware-backed AndroidKeyStore. Key material is never exposed to app
 *    storage, is never hardcoded, and is scoped to this single purpose.
 *  - Enforces TIME-BASED EXPIRY: entries older than {@link #TTL_MS} are treated
 *    as absent and proactively cleared.
 *  - Stores only the minimal rendered weather fields - never raw coordinates.
 *  - {@link #clear()} provides an explicit cleanup hook for retention control.
 */
final class SecureCache {

    private static final String PREFS_FILE = "secure_weather_cache";
    private static final String KEY_PAYLOAD = "payload";
    private static final String KEY_TIMESTAMP = "saved_at";
    private static final long TTL_MS = 15 * 60 * 1000L; // 15 minutes

    private final SharedPreferences prefs;

    SecureCache(Context context) {
        SharedPreferences p;
        try {
            MasterKey masterKey = new MasterKey.Builder(context.getApplicationContext())
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();

            p = EncryptedSharedPreferences.create(
                    context.getApplicationContext(),
                    PREFS_FILE,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM);
        } catch (Exception e) {
            // If encrypted storage cannot be initialised we simply operate without
            // a cache rather than falling back to plaintext storage.
            Logger.w("Encrypted cache unavailable; running without cache");
            p = null;
        }
        this.prefs = p;
    }

    /** @return a non-expired cached result, or {@code null}. */
    WeatherResult read() {
        if (prefs == null) {
            return null;
        }
        long savedAt = prefs.getLong(KEY_TIMESTAMP, 0L);
        if (savedAt == 0L || System.currentTimeMillis() - savedAt > TTL_MS) {
            clear(); // expired -> proactive cleanup
            return null;
        }
        String payload = prefs.getString(KEY_PAYLOAD, null);
        if (payload == null) {
            return null;
        }
        try {
            JSONObject o = new JSONObject(payload);
            return new WeatherResult(
                    o.getDouble("t"),
                    o.getDouble("w"),
                    o.getString("d"));
        } catch (JSONException e) {
            clear();
            return null;
        }
    }

    void write(WeatherResult result) {
        if (prefs == null) {
            return;
        }
        try {
            JSONObject o = new JSONObject();
            o.put("t", result.temperatureC);
            o.put("w", result.windSpeedKmh);
            o.put("d", result.description);
            prefs.edit()
                    .putString(KEY_PAYLOAD, o.toString())
                    .putLong(KEY_TIMESTAMP, System.currentTimeMillis())
                    .apply();
        } catch (JSONException ignored) {
            // Never persist partial/invalid data.
        }
    }

    /** Explicit cleanup for retention control (expiry, reset, teardown). */
    void clear() {
        if (prefs != null) {
            prefs.edit().clear().apply();
        }
    }
}
