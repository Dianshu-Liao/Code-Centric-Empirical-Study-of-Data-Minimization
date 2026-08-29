package com.example.secureprofile;

import android.content.Context;
import android.util.Log;

/**
 * SessionManager – manages the user session lifecycle.
 *
 * Coordinates TokenManager and ProfileManager to provide a unified
 * session API. Triggers cleanup of all locally stored sensitive data
 * on logout, account deletion, and credential reset events.
 *
 * Time-based expiry is enforced: sessions are invalidated when tokens
 * expire or profiles go stale beyond the retention window.
 */
public class SessionManager {

    private static final String TAG = "SessionManager";

    private final TokenManager tokenManager;
    private final ProfileManager profileManager;

    /** Callback interface for session state changes. */
    public interface SessionCallback {
        void onSessionActive();
        void onSessionExpired();
        void onSessionCleared();
    }

    private SessionCallback callback;

    public SessionManager(Context context) {
        this.tokenManager = new TokenManager(context);
        this.profileManager = new ProfileManager(context);
    }

    /**
     * Registers an optional callback for session state changes.
     */
    public void setCallback(SessionCallback callback) {
        this.callback = callback;
    }

    /**
     * Returns true if the user has a valid, non-expired session.
     */
    public boolean isSessionActive() {
        return tokenManager.hasValidTokens() && profileManager.hasProfile();
    }

    /**
     * Returns the TokenManager for direct token operations.
     */
    public TokenManager getTokenManager() {
        return tokenManager;
    }

    /**
     * Returns the ProfileManager for direct profile operations.
     */
    public ProfileManager getProfileManager() {
        return profileManager;
    }

    /**
     * Persists a complete session: stores tokens and profile atomically.
     */
    public void createSession(String accessToken, String refreshToken,
                              String tokenType, long expiresIn, String scope,
                              String userId, String displayName,
                              String email, String avatarUrl) {
        tokenManager.saveTokens(accessToken, refreshToken, tokenType, expiresIn, scope);
        profileManager.saveProfile(userId, displayName, email, avatarUrl);

        if (callback != null) {
            callback.onSessionActive();
        }

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Session created for user: " + userId);
        }
    }

    /**
     * Clears the entire session: tokens, profile, and encryption keys.
     *
     * Call on: logout, account deletion, credential reset.
     */
    public void clearSession() {
        tokenManager.clearTokens();
        profileManager.clearProfile();

        if (callback != null) {
            callback.onSessionCleared();
        }

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Session cleared – all sensitive data removed");
        }
    }

    /**
     * Validates the current session. If expired, triggers cleanup.
     * Called on app resume or when returning from background.
     *
     * @return true if session is still valid
     */
    public boolean validateSession() {
        if (!isSessionActive()) {
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Session invalid – triggering expiry cleanup");
            }
            clearSession();

            if (callback != null) {
                callback.onSessionExpired();
            }
            return false;
        }
        return true;
    }

    /**
     * Refreshes the access token while keeping the session alive.
     */
    public void refreshAccessToken(String newAccessToken, long expiresIn) {
        tokenManager.updateAccessToken(newAccessToken, expiresIn);
    }

    /**
     * Marks the profile as synced with the server.
     */
    public void markProfileSynced() {
        profileManager.markSynced();
    }
}
