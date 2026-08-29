package com.example.profilesync.data.repository;

import android.util.Log;

import com.example.profilesync.BuildConfig;
import com.example.profilesync.data.local.AppDatabase;
import com.example.profilesync.data.local.UserProfileDao;
import com.example.profilesync.data.model.UserProfile;
import com.example.profilesync.data.remote.ApiClient;
import com.example.profilesync.data.remote.ApiService;
import com.example.profilesync.data.remote.ProfileApiResponse;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import retrofit2.Response;

/**
 * Repository that mediates between local Room DB and cloud API.
 * - All operations are scoped to the current user profile id.
 * - Local queries use explicit column projections (enforced by DAO).
 * - Network payloads contain only the fields strictly needed.
 * - Logging guarded by BuildConfig.ENABLE_LOGS.
 */
public class ProfileRepository {

    private static final String TAG = "ProfileRepository";
    private final UserProfileDao dao;
    private final ApiService apiService;
    private final Executor diskExecutor;

    public ProfileRepository(AppDatabase database) {
        this.dao = database.userProfileDao();
        this.apiService = ApiClient.getInstance().getApiService();
        this.diskExecutor = Executors.newSingleThreadExecutor();
    }

    // ---------- Local operations ----------

    public UserProfile getLocalProfile(String profileId) {
        return dao.getProfileById(profileId);
    }

    public List<UserProfile> getLocalProfiles(int limit, int offset) {
        return dao.getProfiles(limit, offset);
    }

    public void saveProfileLocal(UserProfile profile) {
        diskExecutor.execute(() -> {
            profile.setUpdatedAt(System.currentTimeMillis());
            profile.setSyncStatus(1); // pending sync
            dao.upsertProfile(profile);
            if (BuildConfig.ENABLE_LOGS && Log.isLoggable(TAG, Log.DEBUG)) {
                Log.d(TAG, "Profile saved locally: " + profile.getId());
            }
        });
    }

    public List<UserProfile> getPendingSyncProfiles() {
        return dao.getPendingSyncProfiles();
    }

    // ---------- Cloud sync operations ----------

    /**
     * Sync a single profile to the cloud.
     * Transmits only the fields in ProfilePayload — no extraneous data.
     */
    public boolean syncProfileToCloud(UserProfile profile) {
        try {
            ProfileApiResponse.ProfilePayload payload = toPayload(profile);
            Response<ProfileApiResponse> response = apiService.syncProfile(payload).execute();

            if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                // Mark as synced locally
                diskExecutor.execute(() ->
                        dao.updateSyncStatus(profile.getId(), 0, System.currentTimeMillis()));
                return true;
            } else {
                logError("Sync failed: " + (response.errorBody() != null
                        ? response.errorBody().string() : "unknown"));
                return false;
            }
        } catch (IOException e) {
            logError("Sync IO error: " + e.getMessage());
            return false;
        }
    }

    /**
     * Fetch the latest profile from cloud and merge into local DB.
     */
    public UserProfile fetchProfileFromCloud(String profileId) {
        try {
            UserProfile local = dao.getProfileById(profileId);
            long since = (local != null) ? local.getUpdatedAt() : 0;

            Response<ProfileApiResponse> response = apiService.getProfile(profileId, since).execute();

            if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                ProfileApiResponse.ProfilePayload payload = response.body().getProfile();
                if (payload != null) {
                    UserProfile merged = fromPayload(payload);
                    merged.setSyncStatus(0); // synced
                    diskExecutor.execute(() -> dao.upsertProfile(merged));
                    return merged;
                }
            }
        } catch (IOException e) {
            logError("Fetch IO error: " + e.getMessage());
        }
        return null;
    }

    /**
     * Sync all pending profiles. Called by WorkManager.
     */
    public int syncAllPending() {
        List<UserProfile> pending = dao.getPendingSyncProfiles();
        int successCount = 0;
        for (UserProfile profile : pending) {
            if (syncProfileToCloud(profile)) {
                successCount++;
            }
        }
        return successCount;
    }

    // ---------- Deletion ----------

    public void deleteProfile(String profileId) {
        diskExecutor.execute(() -> {
            dao.deleteProfile(profileId);
            // Also attempt cloud deletion
            try {
                apiService.deleteProfile(profileId).execute();
            } catch (IOException e) {
                logError("Delete cloud error: " + e.getMessage());
            }
        });
    }

    public void deleteAllLocalProfiles() {
        diskExecutor.execute(dao::deleteAllProfiles);
    }

    // ---------- Helpers ----------

    private ProfileApiResponse.ProfilePayload toPayload(UserProfile profile) {
        ProfileApiResponse.ProfilePayload payload = new ProfileApiResponse.ProfilePayload();
        // Only the fields strictly required for sync — no bundled unrelated attributes
        payload.setId(profile.getId());
        payload.setDisplayName(profile.getDisplayName());
        payload.setEmail(profile.getEmail());
        payload.setBio(profile.getBio());
        payload.setAvatarUrl(profile.getAvatarUrl());
        payload.setUpdatedAt(profile.getUpdatedAt());
        return payload;
    }

    private UserProfile fromPayload(ProfileApiResponse.ProfilePayload payload) {
        UserProfile profile = new UserProfile();
        profile.setId(payload.getId());
        profile.setDisplayName(payload.getDisplayName());
        profile.setEmail(payload.getEmail());
        profile.setBio(payload.getBio());
        profile.setAvatarUrl(payload.getAvatarUrl());
        profile.setUpdatedAt(payload.getUpdatedAt());
        profile.setSyncStatus(0);
        return profile;
    }

    private void logError(String message) {
        if (BuildConfig.ENABLE_LOGS && Log.isLoggable(TAG, Log.ERROR)) {
            Log.e(TAG, message);
        }
    }
}
