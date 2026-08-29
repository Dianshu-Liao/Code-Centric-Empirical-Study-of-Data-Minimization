package com.example.privatenotes;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

public final class EncryptedNoteStore {

    private EncryptedNoteStore() {}

    private static final String FILE_NAME = "private_notes_store";
    private static final String KEY_NOTE = "note";
    private static final String KEY_SAVED_AT = "saved_at_ms";

    // Retention policy: keep note, but enforce time-based expiry on read.
    private static final long NOTE_TTL_MS = 30L * 24L * 60L * 60L * 1000L; // 30 days

    private static SharedPreferences prefs(Context context) {
        try {
            MasterKey masterKey = new MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();

            return EncryptedSharedPreferences.create(
                    context,
                    FILE_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static void save(Context context, String note) {
        // Data minimization: store only the note text and a timestamp.
        prefs(context).edit()
                .putString(KEY_NOTE, note == null ? "" : note)
                .putLong(KEY_SAVED_AT, System.currentTimeMillis())
                .apply();
    }

    public static String load(Context context) {
        SharedPreferences p = prefs(context);
        long savedAt = p.getLong(KEY_SAVED_AT, 0L);
        if (savedAt > 0L) {
            long age = System.currentTimeMillis() - savedAt;
            if (age > NOTE_TTL_MS) {
                clear(context);
                return "";
            }
        }
        return p.getString(KEY_NOTE, "");
    }

    public static void clear(Context context) {
        prefs(context).edit().clear().apply();
    }
}
