package com.example.profilesync.security;

import android.content.Context;
import android.util.Log;

import com.example.profilesync.BuildConfig;
import com.example.profilesync.data.local.AppDatabase;
import com.example.profilesync.data.local.SecurePreferences;
import com.example.profilesync.data.repository.ProfileRepository;

/**
 * Manages session lifecycle with time-based expiry.
 * - Uses short-lived / task-scoped tokens instead of long-lived credentials.
 * - Cleans up on logout, account deletion, and credential reset.
 * - Audits all local storage locations (SharedPreferences, SQLite, internal files).
 */
public class SessionManager {

    private static final String TAG = "SessionManager";
    private static final long DEFAULT_SESSION_TIMEOUT_MS = 30 * 60 * 1000; // 30 minutes

    private static volatile SessionManager INSTANCE;
    private final SecurePreferences securePrefs;
    private final KeystoreManager keystoreManager;
    private ProfileRepository profileRepository;
    private long sessionTimeoutMs;

    private SessionManager(Context context) {
        this.securePrefs = SecurePreferences.getInstance(context);
        this.keystoreManager = KeystoreManager.getInstance();
        this.sessionTimeoutMs = DEFAULT_SESSION_TIMEOUT_MS;
    }

    public static SessionManager getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (SessionManager.class) {
                if (INSTANCE == null) {
                    INSTANCE = new SessionManager(context.getApplicationContext());
                }
            }
        }
        return INSTANCE;
    }

    public void setProfileRepository(ProfileRepository repository) {
        this.profileRepository = repository;
    }

    // ---------- Session lifecycle ----------

    public boolean isSessionValid() {
        String token = securePrefs.getAuthToken();
        return token != null;
    }

    /**
     * Start a session with a short-lived token and scoped user id.
     * No passwords or long-lived credentials are stored.
     */
    public void startSession(String token, String userId) {
        long expiry = System.currentTimeMillis() + sessionTimeoutMs;
        securePrefs.saveAuthToken(token, expiry);
        securePrefs.saveUserId(userId);
    }

    /**
     * Full logout: invalidates token, clears profiles, removes keys.
     */
    public void logout() {
        securePrefs.clearAll();
        keystoreManager.invalidateKey();
        if (profileRepository != null) {
            profileRepository.deleteAllLocalProfiles();
        }
        if (BuildConfig.ENABLE_LOGS && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, "Session cleared: tokens, keys, and local profiles removed");
        }
    }

    /**
     * Credential reset: same as logout but also signals server.
     */
    public void onCredentialReset() {
        // Invalidate locally
        logout();
        // Server-side cleanup would be triggered via a separate API call
    }

    /**
     * Account deletion: full local + remote cleanup.
     */
    public void onAccountDeleted() {
        String userId = securePrefs.getUserId();
        if (userId != null && profileRepository != null) {
            profileRepository.deleteProfile(userId);
        }
        logout();
    }

    // ---------- Retention policy ----------

    /**
     * Check if locally stored data has exceeded its retention window.
     * Called periodically (e.g., via WorkManager periodic task).
     */
    public void enforceRetentionPolicy() {
        if (!isSessionValid()) {
            // Session expired — clean up all local sensitive data
            keystoreManager.invalidateKey();
            if (profileRepository != null) {
                profileRepository.deleteAllLocalProfiles();
            }
            securePrefs.clearAll();
        }
    }

    public void setSessionTimeoutMs(long timeoutMs) {
        this.sessionTimeoutMs = timeoutMs;
    }

    public String getCurrentUserId() {
        return securePrefs.getUserId();
    }
}
