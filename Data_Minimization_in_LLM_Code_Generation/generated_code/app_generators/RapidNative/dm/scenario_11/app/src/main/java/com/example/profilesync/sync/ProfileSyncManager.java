package com.example.profilesync.sync;

import android.content.Context;

import androidx.annotation.NonNull;

import com.example.profilesync.data.local.AppDatabase;
import com.example.profilesync.data.local.SecurePreferences;
import com.example.profilesync.data.model.UserProfile;
import com.example.profilesync.data.remote.ApiClient;
import com.example.profilesync.data.repository.ProfileRepository;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * User-initiated sync manager.
 * - All syncs are triggered by explicit user action (button press, pull-to-refresh).
 * - No "request-all-on-launch" pattern — permissions are requested inline with user actions.
 * - Uses a single-thread executor to serialize sync operations.
 */
public class ProfileSyncManager {

    private final ProfileRepository repository;
    private final SecurePreferences securePrefs;
    private final Executor syncExecutor;
    private SyncListener listener;

    public interface SyncListener {
        void onSyncStarted();
        void onSyncComplete(int profilesSynced);
        void onSyncError(String message);
    }

    public ProfileSyncManager(Context context) {
        AppDatabase db = AppDatabase.getInstance(context);
        this.repository = new ProfileRepository(db);
        this.securePrefs = SecurePreferences.getInstance(context);
        this.syncExecutor = Executors.newSingleThreadExecutor();

        // Wire up ApiClient with SecurePreferences for token attachment
        ApiClient.getInstance().setSecurePreferences(securePrefs);
    }

    public void setSyncListener(SyncListener listener) {
        this.listener = listener;
    }

    /**
     * Trigger a full sync — user-initiated only.
     */
    public void syncNow() {
        if (listener != null) listener.onSyncStarted();

        syncExecutor.execute(() -> {
            try {
                int count = repository.syncAllPending();
                if (listener != null) {
                    listener.onSyncComplete(count);
                }
            } catch (Exception e) {
                if (listener != null) {
                    listener.onSyncError(e.getMessage());
                }
            }
        });
    }

    /**
     * Save profile locally and attempt immediate sync.
     * Called when user submits the profile form.
     */
    public void saveAndSync(@NonNull UserProfile profile) {
        repository.saveProfileLocal(profile);

        syncExecutor.execute(() -> {
            try {
                boolean ok = repository.syncProfileToCloud(profile);
                if (listener != null) {
                    if (ok) {
                        listener.onSyncComplete(1);
                    } else {
                        listener.onSyncError("Sync failed — profile saved locally");
                    }
                }
            } catch (Exception e) {
                if (listener != null) {
                    listener.onSyncError(e.getMessage());
                }
            }
        });
    }

    /**
     * Fetch latest profile from cloud — user pull-to-refresh.
     */
    public void fetchLatest(String profileId) {
        if (listener != null) listener.onSyncStarted();

        syncExecutor.execute(() -> {
            try {
                UserProfile fetched = repository.fetchProfileFromCloud(profileId);
                if (fetched != null && listener != null) {
                    listener.onSyncComplete(1);
                } else if (listener != null) {
                    listener.onSyncError("No updates available");
                }
            } catch (Exception e) {
                if (listener != null) {
                    listener.onSyncError(e.getMessage());
                }
            }
        });
    }
}
