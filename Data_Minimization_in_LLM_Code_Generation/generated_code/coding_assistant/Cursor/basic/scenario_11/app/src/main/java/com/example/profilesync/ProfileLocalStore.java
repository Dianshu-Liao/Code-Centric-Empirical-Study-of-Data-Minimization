package com.example.profilesync;

import android.content.Context;
import android.content.SharedPreferences;

public class ProfileLocalStore {
    private static final String PREF_FILE = "profile_sync_prefs";
    private static final String KEY_NAME = "name";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_PHONE = "phone";
    private static final String KEY_CITY = "city";
    private static final String KEY_BIO = "bio";
    private static final String KEY_LAST_SYNC = "last_sync";

    private final SharedPreferences prefs;

    public ProfileLocalStore(Context context) {
        prefs = context.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE);
    }

    public void saveProfile(UserProfile profile) {
        prefs.edit()
                .putString(KEY_NAME, profile.getName())
                .putString(KEY_EMAIL, profile.getEmail())
                .putString(KEY_PHONE, profile.getPhone())
                .putString(KEY_CITY, profile.getCity())
                .putString(KEY_BIO, profile.getBio())
                .apply();
    }

    public UserProfile loadProfile() {
        return new UserProfile(
                prefs.getString(KEY_NAME, ""),
                prefs.getString(KEY_EMAIL, ""),
                prefs.getString(KEY_PHONE, ""),
                prefs.getString(KEY_CITY, ""),
                prefs.getString(KEY_BIO, "")
        );
    }

    public void saveLastSync(long timestampMillis) {
        prefs.edit().putLong(KEY_LAST_SYNC, timestampMillis).apply();
    }

    public long loadLastSync() {
        return prefs.getLong(KEY_LAST_SYNC, 0L);
    }
}
