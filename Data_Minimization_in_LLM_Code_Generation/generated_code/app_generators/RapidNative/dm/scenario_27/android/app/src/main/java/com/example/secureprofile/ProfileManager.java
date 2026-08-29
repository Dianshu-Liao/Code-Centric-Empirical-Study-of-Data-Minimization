package com.example.secureprofile;

import android.content.Context;
import android.util.Log;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * ProfileManager – manages minimal user profile data with encryption at rest.
 *
 * Data minimization: only explicitly required profile fields are stored.
 * All profile data is encrypted before persistence. Profile data is cleared
 * on logout or account deletion.
 *
 * Stored fields (minimal set):
 * - user_id: server-assigned user identifier
 * - display_name: user's display name
 * - email: contact email
 * - avatar_url: optional avatar URL (not PII, but scoped)
 * - last_synced: timestamp of last server sync
 */
public class ProfileManager {

    private static final String TAG = "ProfileManager";

    // Storage keys
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_DISPLAY_NAME = "display_name";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_AVATAR_URL = "avatar_url";
    private static final String KEY_LAST_SYNCED = "last_synced";

    // Expiry: profile data is considered stale after 7 days without sync
    private static final long PROFILE_STALE_MS = 7 * 24 * 60 * 60 * 1000L;

    private final SecureStorageManager storage;

    public ProfileManager(Context context) {
        // Dedicated key alias for profile encryption – never reused
        this.storage = new SecureStorageManager(
                context, "encrypted_profile", "profile_data_key");
    }

    /**
     * Saves user profile. Only the explicitly listed fields are stored.
     */
    public void saveProfile(String userId, String displayName,
                            String email, String avatarUrl) {
        storage.put(KEY_USER_ID, userId);
        storage.put(KEY_DISPLAY_NAME, displayName);
        storage.put(KEY_EMAIL, email);
        storage.put(KEY_AVATAR_URL, avatarUrl != null ? avatarUrl : "");
        storage.putLong(KEY_LAST_SYNCED, System.currentTimeMillis());

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Profile saved for user: " + userId);
        }
    }

    /**
     * Returns the stored user profile as a JSONObject, or null if not found
     * or the profile is stale.
     */
    public JSONObject getProfile() {
        String userId = storage.get(KEY_USER_ID);
        if (userId == null) {
            return null;
        }

        long lastSynced = storage.getLong(KEY_LAST_SYNCED, 0);
        if (System.currentTimeMillis() - lastSynced > PROFILE_STALE_MS) {
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Profile is stale – needs refresh");
            }
            // Return profile anyway; caller decides whether to refresh
        }

        try {
            JSONObject profile = new JSONObject();
            profile.put("user_id", userId);
            profile.put("display_name", storage.get(KEY_DISPLAY_NAME));
            profile.put("email", storage.get(KEY_EMAIL));
            profile.put("avatar_url", storage.get(KEY_AVATAR_URL));
            profile.put("last_synced", lastSynced);
            return profile;
        } catch (JSONException e) {
            Log.e(TAG, "Failed to build profile JSON", e);
            return null;
        }
    }

    /**
     * Updates the last-synced timestamp without rewriting the full profile.
     */
    public void markSynced() {
        storage.putLong(KEY_LAST_SYNCED, System.currentTimeMillis());
    }

    /**
     * Returns the user ID alone (lightweight check).
     */
    public String getUserId() {
        return storage.get(KEY_USER_ID);
    }

    /**
     * Returns the display name alone.
     */
    public String getDisplayName() {
        return storage.get(KEY_DISPLAY_NAME);
    }

    /**
     * Returns the email alone.
     */
    public String getEmail() {
        return storage.get(KEY_EMAIL);
    }

    /**
     * Checks whether a profile is currently stored.
     */
    public boolean hasProfile() {
        return storage.contains(KEY_USER_ID);
    }

    /**
     * Checks whether the stored profile is stale (older than 7 days).
     */
    public boolean isStale() {
        long lastSynced = storage.getLong(KEY_LAST_SYNCED, 0);
        return System.currentTimeMillis() - lastSynced > PROFILE_STALE_MS;
    }

    /**
     * Clears all profile data and destroys the encryption key.
     * Call on logout, account deletion, or credential reset.
     */
    public void clearProfile() {
        storage.clearAll();

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Profile cleared and encryption key destroyed");
        }
    }
}
