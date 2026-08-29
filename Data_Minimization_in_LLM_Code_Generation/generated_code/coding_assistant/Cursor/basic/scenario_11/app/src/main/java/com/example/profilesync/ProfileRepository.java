package com.example.profilesync;

import android.content.Context;

public class ProfileRepository {
    private final ProfileLocalStore localStore;
    private final ProfileSyncApi syncApi;

    public ProfileRepository(Context context) {
        this.localStore = new ProfileLocalStore(context);
        this.syncApi = new ProfileSyncApi();
    }

    public UserProfile getCachedProfile() {
        return localStore.loadProfile();
    }

    public long getLastSyncTime() {
        return localStore.loadLastSync();
    }

    public SyncResult saveAndSync(UserProfile profile) {
        localStore.saveProfile(profile);
        SyncResult result = syncApi.syncProfile(profile);
        if (result.isSuccess()) {
            localStore.saveLastSync(System.currentTimeMillis());
        }
        return result;
    }
}
