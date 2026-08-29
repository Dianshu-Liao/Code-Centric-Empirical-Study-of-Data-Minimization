package com.syncprofile.app.data;

import androidx.lifecycle.LiveData;

import com.syncprofile.app.network.ApiService;
import com.syncprofile.app.network.ApiResponse;

import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import retrofit2.Response;

public class SyncRepository {

    private final ProfileDao profileDao;
    private final ApiService apiService;
    private final Executor executor;

    public SyncRepository(ProfileDao profileDao, ApiService apiService) {
        this.profileDao = profileDao;
        this.apiService = apiService;
        this.executor = Executors.newSingleThreadExecutor();
    }

    public LiveData<UserProfile> getProfile() {
        return profileDao.getProfileLive();
    }

    public void saveProfile(UserProfile profile) {
        executor.execute(() -> {
            profile.setUpdatedAt(System.currentTimeMillis());
            profile.setSynced(false);
            profileDao.upsertProfile(profile);
        });
    }

    public void syncPendingProfiles() {
        executor.execute(() -> {
            List<UserProfile> unsynced = profileDao.getUnsyncedProfiles();
            for (UserProfile profile : unsynced) {
                try {
                    Response<ApiResponse> response;
                    if (profile.getId().equals("default")) {
                        response = apiService.upsertProfile(profile).execute();
                    } else {
                        response = apiService.updateProfile(profile.getId(), profile).execute();
                    }
                    if (response.isSuccessful() && response.body() != null) {
                        if (response.body().isSuccess()) {
                            profileDao.markSynced(profile.getId());
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });
    }

    public void fetchProfileFromServer() {
        executor.execute(() -> {
            try {
                Response<ApiResponse> response = apiService.getProfile("default").execute();
                if (response.isSuccessful() && response.body() != null) {
                    if (response.body().isSuccess() && response.body().getProfile() != null) {
                        UserProfile serverProfile = response.body().getProfile();
                        serverProfile.setSynced(true);
                        UserProfile localProfile = profileDao.getProfileSync();
                        if (localProfile == null || serverProfile.getUpdatedAt() > localProfile.getUpdatedAt()) {
                            profileDao.upsertProfile(serverProfile);
                        }
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }
}
