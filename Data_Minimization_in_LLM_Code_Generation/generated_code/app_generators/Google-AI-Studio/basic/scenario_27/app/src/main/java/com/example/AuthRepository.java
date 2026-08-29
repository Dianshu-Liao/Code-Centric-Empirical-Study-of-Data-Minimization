package com.example;

import android.content.Context;
import java.util.UUID;

/**
 * Repository performing authentication operations and storing token & profile
 * details into local storage for offline reuse.
 */
public class AuthRepository {

    public interface AuthCallback {
        void onSuccess(UserProfile profile, AuthToken token, String message);
        void onError(String error);
    }

    private final SessionManager sessionManager;

    public AuthRepository(Context context) {
        this.sessionManager = new SessionManager(context);
    }

    public SessionManager getSessionManager() {
        return sessionManager;
    }

    /**
     * Simulates authenticating user and storing credentials on device for offline reuse.
     */
    public void login(String username, String email, AuthCallback callback) {
        if (username.trim().isEmpty() || email.trim().isEmpty()) {
            callback.onError("Username and Email are required.");
            return;
        }

        // Generate synthetic userId and tokens
        String userId = "usr_" + UUID.randomUUID().toString().substring(0, 8);
        String accessToken = "eyJhbGciOiJIUzI1NiJ9.eyJsubIoi" + UUID.randomUUID().toString().replace("-", "") + ".offline_reuse_token";
        String refreshToken = "rt_" + UUID.randomUUID().toString().replace("-", "");

        // Token valid for 7 days (604,800 seconds)
        AuthToken token = new AuthToken(accessToken, refreshToken, 604800);

        UserProfile profile = new UserProfile(
                userId,
                username,
                email,
                username.toLowerCase().replaceAll("\\s+", "_"),
                "Administrator",
                "Mobile Security Developer exploring offline persistence and token reuse."
        );

        boolean saved = sessionManager.saveSession(profile, token);
        if (saved) {
            callback.onSuccess(profile, token, "Session created and saved to local device storage for offline reuse.");
        } else {
            callback.onError("Failed to persist session to local storage.");
        }
    }

    /**
     * Refreshes the authentication token and saves updated token to device storage.
     */
    public void refreshToken(AuthCallback callback) {
        if (!sessionManager.hasActiveSession()) {
            callback.onError("No active session found on device to refresh.");
            return;
        }

        UserProfile profile = sessionManager.getUserProfile();
        String newAccessToken = "eyJhbGciOiJIUzI1NiJ9.refreshed_" + UUID.randomUUID().toString().replace("-", "") + ".token";
        String newRefreshToken = "rt_refreshed_" + UUID.randomUUID().toString().replace("-", "");

        // Extend expiration by another 7 days
        AuthToken newToken = new AuthToken(newAccessToken, newRefreshToken, 604800);

        boolean updated = sessionManager.saveSession(profile, newToken);
        if (updated) {
            callback.onSuccess(profile, newToken, "Token refreshed and updated in offline device storage.");
        } else {
            callback.onError("Failed to update refreshed token in device storage.");
        }
    }

    /**
     * Updates user profile locally on device.
     */
    public boolean updateProfileLocally(UserProfile updatedProfile) {
        return sessionManager.updateUserProfile(updatedProfile);
    }

    /**
     * Clears device session.
     */
    public boolean logout() {
        return sessionManager.clearSession();
    }
}
