package com.syncprofile.app.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.syncprofile.app.SyncApplication;
import com.syncprofile.app.data.SyncRepository;
import com.syncprofile.app.data.UserProfile;
import com.syncprofile.app.network.NetworkUtil;

public class ProfileViewModel extends AndroidViewModel {

    private final SyncRepository repository;
    private final LiveData<UserProfile> profile;
    private final MutableLiveData<Boolean> saveSuccess = new MutableLiveData<>();
    private final MutableLiveData<String> syncStatus = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);

    public ProfileViewModel(@NonNull Application application) {
        super(application);
        repository = SyncApplication.getRepository();
        profile = repository.getProfile();
    }

    public LiveData<UserProfile> getProfile() {
        return profile;
    }

    public LiveData<Boolean> getSaveSuccess() {
        return saveSuccess;
    }

    public LiveData<String> getSyncStatus() {
        return syncStatus;
    }

    public LiveData<Boolean> getIsLoading() {
        return isLoading;
    }

    public void saveProfile(UserProfile updatedProfile) {
        isLoading.setValue(true);
        repository.saveProfile(updatedProfile);
        saveSuccess.setValue(true);
        syncStatus.setValue("Saved locally");
        isLoading.setValue(false);
    }

    public void syncNow() {
        isLoading.setValue(true);
        if (NetworkUtil.isNetworkAvailable(getApplication())) {
            syncStatus.setValue("Syncing...");
            repository.syncPendingProfiles();
            repository.fetchProfileFromServer();
            syncStatus.setValue("Sync complete");
        } else {
            syncStatus.setValue("No network – saved offline");
        }
        isLoading.setValue(false);
    }

    public void pullFromServer() {
        isLoading.setValue(true);
        if (NetworkUtil.isNetworkAvailable(getApplication())) {
            syncStatus.setValue("Pulling from server...");
            repository.fetchProfileFromServer();
            syncStatus.setValue("Pull complete");
        } else {
            syncStatus.setValue("No network connection");
        }
        isLoading.setValue(false);
    }
}
