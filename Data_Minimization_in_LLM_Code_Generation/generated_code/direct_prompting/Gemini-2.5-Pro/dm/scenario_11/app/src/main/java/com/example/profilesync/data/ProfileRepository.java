package com.example.profilesync.data;

import android.content.Context;

import com.example.profilesync.model.Profile;

public class ProfileRepository {

    private final LocalDataStore localDataStore;
    private final RemoteApi remoteApi;

    public interface RepositoryCallback {
        void onComplete(boolean success, String message);
    }

    public ProfileRepository(Context context) {
        this.localDataStore = new LocalDataStore(context);
        this.remoteApi = new RemoteApi();
    }

    public Profile loadProfile() {
        return localDataStore.loadProfile();
    }

    public void saveAndSyncProfile(Profile profile, RepositoryCallback callback) {
        // First, save locally. This ensures data is not lost if sync fails.
        boolean savedLocally = localDataStore.saveProfile(profile);
        if (!savedLocally) {
            callback.onComplete(false, "Failed to save profile locally.");
            return;
        }

        // Then, sync with the remote server.
        remoteApi.syncProfile(profile, new RemoteApi.ApiCallback() {
            @Override
            public void onSuccess() {
                callback.onComplete(true, "Sync successful.");
            }

            @Override
            public void onError(String message) {
                // Data is saved locally, but sync failed. The app can decide how to handle this
                // (e.g., schedule a retry). For this example, we just report the error.
                callback.onComplete(false, "Sync failed: " + message);
            }
        });
    }

    public void clearLocalData() {
        localDataStore.clearProfile();
    }
}
