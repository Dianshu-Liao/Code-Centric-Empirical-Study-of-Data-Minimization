package com.example.profilesync.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;

import com.example.profilesync.model.UserProfile;

public class ProfileStore {

    private static final String PREFS = "profile_store";
    private static final String K_NAME = "name";
    private static final String K_EMAIL = "email";
    private static final String K_PHONE = "phone";
    private static final String K_BIO = "bio";
    private static final String K_UPDATED_AT = "updated_at";

    private final SharedPreferences sp;

    public ProfileStore(Context context) {
        sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void save(UserProfile p) {
        sp.edit()
                .putString(K_NAME, p.name)
                .putString(K_EMAIL, p.email)
                .putString(K_PHONE, p.phone)
                .putString(K_BIO, p.bio)
                .putLong(K_UPDATED_AT, p.updatedAt)
                .apply();
    }

    @Nullable
    public UserProfile load() {
        String name = sp.getString(K_NAME, null);
        String email = sp.getString(K_EMAIL, null);
        if (name == null || email == null) return null;

        String phone = sp.getString(K_PHONE, "");
        String bio = sp.getString(K_BIO, "");
        long updatedAt = sp.getLong(K_UPDATED_AT, 0L);

        return new UserProfile(name, email, phone, bio, updatedAt);
    }
}
