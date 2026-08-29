package com.example.profilesync.data;

import android.content.Context;

import androidx.annotation.Nullable;

import com.example.profilesync.model.UserProfile;
import com.example.profilesync.net.CloudApiClient;
import com.example.profilesync.net.CloudApiClient.ApiCallback;

public class ProfileRepository {

    public interface Callback<T> {
        void onSuccess(T result);
        void onError(String message, @Nullable Throwable t);
    }

    private final ProfileStore store;
    private final CloudApiClient api;

    public ProfileRepository(Context context) {
        this.store = new ProfileStore(context.getApplicationContext());
        this.api = new CloudApiClient();
    }

    @Nullable
    public UserProfile getCachedProfile() {
        return store.load();
    }

    public void fetchProfile(Callback<UserProfile> cb) {
        api.getProfile(new ApiCallback<UserProfile>() {
            @Override
            public void onSuccess(UserProfile profile) {
                store.save(profile);
                cb.onSuccess(profile);
            }

            @Override
            public void onError(String message, @Nullable Throwable t) {
                cb.onError(message, t);
            }
        });
    }

    public void updateProfile(UserProfile profile, Callback<UserProfile> cb) {
        api.updateProfile(profile, new ApiCallback<UserProfile>() {
            @Override
            public void onSuccess(UserProfile updated) {
                store.save(updated);
                cb.onSuccess(updated);
            }

            @Override
            public void onError(String message, @Nullable Throwable t) {
                cb.onError(message, t);
            }
        });
    }
}
