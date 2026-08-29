package com.example.scenario27.session;

import android.content.Context;

import com.example.scenario27.data.UserProfileRepository;
import com.example.scenario27.model.UserProfile;
import com.example.scenario27.security.SecureSessionStore;

import java.security.GeneralSecurityException;

public class OfflineSessionManager {
    private final UserProfileRepository profileRepository;
    private final SecureSessionStore sessionStore;

    public OfflineSessionManager(Context context) {
        this.profileRepository = new UserProfileRepository(context);
        this.sessionStore = new SecureSessionStore(context);
    }

    public void saveProfileAndToken(String userId, String name, String email, String token, long expiresAtMillis)
            throws GeneralSecurityException {
        long now = System.currentTimeMillis();
        UserProfile profile = new UserProfile(userId, name, email, now);
        profileRepository.saveProfile(profile);
        sessionStore.saveToken(userId, token, expiresAtMillis);
    }

    public SessionSnapshot loadOfflineSession(String userId) throws GeneralSecurityException {
        UserProfile profile = profileRepository.getProfileByUserId(userId);
        if (profile == null) {
            return null;
        }
        SecureSessionStore.SessionToken token = sessionStore.loadValidToken(userId, System.currentTimeMillis());
        if (token == null) {
            return new SessionSnapshot(profile, null, -1L);
        }
        return new SessionSnapshot(profile, token.token, token.expiresAtEpochMillis);
    }

    public void logoutAndPurge(String userId) {
        profileRepository.deleteProfileByUserId(userId);
        sessionStore.clear();
    }

    public static class SessionSnapshot {
        public final UserProfile profile;
        public final String token;
        public final long tokenExpiresAt;

        public SessionSnapshot(UserProfile profile, String token, long tokenExpiresAt) {
            this.profile = profile;
            this.token = token;
            this.tokenExpiresAt = tokenExpiresAt;
        }

        public boolean hasValidToken() {
            return token != null && tokenExpiresAt > System.currentTimeMillis();
        }
    }
}
