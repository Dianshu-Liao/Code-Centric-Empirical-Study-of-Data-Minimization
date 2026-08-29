package com.secureapp.session;

import android.content.Context;

import com.secureapp.security.BiometricAuthManager;
import com.secureapp.security.CryptoHelper;
import com.secureapp.security.SecureStorage;
import com.secureapp.util.Logger;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.UUID;

/**
 * Manages the full lifecycle of a local user session:
 *   - creation (after remote auth)
 *   - encrypted persistence
 *   - time-based expiry
 *   - biometric-protected unlock
 *   - cleanup on logout / expiry / credential reset
 *
 * This is the SINGLE entry point for all session state — no other class
 * reads or writes session data directly.
 */
public class SessionManager {

    private static SessionManager instance;

    private final SecureStorage secureStorage;
    private final TokenProvider tokenProvider;
    private final Context appContext;

    // In-memory only — never persisted
    private String currentAccessToken;
    private String currentSessionId;

    private SessionManager(Context context) {
        this.appContext = context.getApplicationContext();
        this.tokenProvider = new TokenProvider();
        try {
            this.secureStorage = new SecureStorage(appContext);
        } catch (GeneralSecurityException | IOException e) {
            throw new RuntimeException("Failed to initialise encrypted storage", e);
        }
    }

    public static synchronized SessionManager getInstance(Context context) {
        if (instance == null) {
            instance = new SessionManager(context);
        }
        return instance;
    }

    // ==================================================================
    // Session life cycle
    // ==================================================================

    /**
     * Start a new session after successful remote authentication.
     *
     * @param username        Sanitised username
     * @param credentialProof One-time proof (never the raw password)
     * @return true if the session was created successfully
     */
    public boolean startSession(String username, String credentialProof) {
        TokenProvider.TokenPair tokens = tokenProvider.obtainTokens(username, credentialProof);
        if (tokens == null) {
            Logger.warn("Failed to obtain tokens — session not started");
            return false;
        }

        String sessionId = UUID.randomUUID().toString();
        long expiry = System.currentTimeMillis() + tokenProvider.getTokenTtlMs();

        // Persist to encrypted storage
        secureStorage.saveAccessToken(tokens.accessToken);
        secureStorage.saveRefreshToken(tokens.refreshToken);
        secureStorage.saveSessionId(sessionId);
        secureStorage.saveSessionExpiry(expiry);

        // Cache in memory for the current process
        currentAccessToken = tokens.accessToken;
        currentSessionId = sessionId;

        Logger.debug("Session started: " + sessionId + " expires in " +
                (tokenProvider.getTokenTtlMs() / 1000) + "s");
        return true;
    }

    /**
     * Attempt to restore a session from encrypted storage.
     * Called on app cold-start.
     *
     * @return true if a valid, non-expired session exists
     */
    public boolean restoreSession() {
        if (secureStorage.isSessionExpired()) {
            Logger.debug("Stored session is expired — discarding");
            clearSession();
            return false;
        }

        String token = secureStorage.getAccessToken();
        String sessionId = secureStorage.getSessionId();

        if (token == null || sessionId == null) {
            Logger.debug("No stored session found");
            return false;
        }

        currentAccessToken = token;
        currentSessionId = sessionId;
        Logger.debug("Session restored: " + sessionId);
        return true;
    }

    /**
     * Refresh an expired access token using the stored refresh token.
     *
     * @return true if the refresh succeeded
     */
    public boolean refreshSession() {
        String refreshToken = secureStorage.getRefreshToken();
        if (refreshToken == null) {
            Logger.warn("No refresh token available");
            clearSession();
            return false;
        }

        TokenProvider.TokenPair tokens = tokenProvider.refreshTokens(refreshToken);
        if (tokens == null) {
            Logger.warn("Token refresh failed — clearing session");
            clearSession();
            return false;
        }

        long expiry = System.currentTimeMillis() + tokenProvider.getTokenTtlMs();

        secureStorage.saveAccessToken(tokens.accessToken);
        secureStorage.saveRefreshToken(tokens.refreshToken);
        secureStorage.saveSessionExpiry(expiry);

        currentAccessToken = tokens.accessToken;
        Logger.debug("Session refreshed");
        return true;
    }

    /**
     * Full session teardown: clear storage, invalidate keys, wipe memory.
     * Called on logout, account deletion, and credential reset.
     */
    public void clearSession() {
        // Wipe encrypted prefs
        secureStorage.clearAll();

        // Invalidate hardware-backed keys
        try {
            CryptoHelper.deleteKey("session_token_key");
        } catch (Exception e) {
            Logger.warn("Failed to delete session token key", e);
        }

        // Wipe in-memory tokens
        currentAccessToken = null;
        currentSessionId = null;

        Logger.debug("Session fully cleared");
    }

    // ==================================================================
    // Query methods
    // ==================================================================

    public boolean isSessionActive() {
        return currentAccessToken != null
                && currentSessionId != null
                && !secureStorage.isSessionExpired();
    }

    public String getAccessToken() {
        if (secureStorage.isSessionExpired()) {
            return null;
        }
        return currentAccessToken;
    }

    public String getSessionId() {
        return currentSessionId;
    }

    public long getRemainingSessionMs() {
        long expiry = secureStorage.getSessionExpiry();
        if (expiry == 0L) return 0L;
        return Math.max(0L, expiry - System.currentTimeMillis());
    }
}
