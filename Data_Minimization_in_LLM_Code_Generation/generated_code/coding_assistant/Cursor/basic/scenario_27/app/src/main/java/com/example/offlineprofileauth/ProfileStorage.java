package com.example.offlineprofileauth;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

public class ProfileStorage {
    private static final String PREF_NAME = "offline_profile_auth_prefs";
    private static final String KEY_NAME = "key_name";
    private static final String KEY_EMAIL = "key_email";
    private static final String KEY_AUTH_TOKEN = "key_auth_token";
    private static final String KEY_SAVED_AT = "key_saved_at";

    private final SharedPreferences preferences;

    public ProfileStorage(Context context) {
        this.preferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void save(UserProfile profile) {
        preferences.edit()
                .putString(KEY_NAME, profile.getName())
                .putString(KEY_EMAIL, profile.getEmail())
                .putString(KEY_AUTH_TOKEN, profile.getAuthToken())
                .putLong(KEY_SAVED_AT, profile.getSavedAtEpochMillis())
                .apply();
    }

    public UserProfile load() {
        String name = preferences.getString(KEY_NAME, "");
        String email = preferences.getString(KEY_EMAIL, "");
        String token = preferences.getString(KEY_AUTH_TOKEN, "");
        long savedAt = preferences.getLong(KEY_SAVED_AT, 0L);

        if (TextUtils.isEmpty(name) && TextUtils.isEmpty(email) && TextUtils.isEmpty(token)) {
            return null;
        }
        return new UserProfile(name, email, token, savedAt);
    }

    public void clear() {
        preferences.edit().clear().apply();
    }
}
