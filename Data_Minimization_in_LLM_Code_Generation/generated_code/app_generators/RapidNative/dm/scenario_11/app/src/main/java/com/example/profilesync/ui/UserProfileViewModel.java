package com.example.profilesync.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;

import com.example.profilesync.data.local.SecurePreferences;
import com.example.profilesync.data.model.UserProfile;
import com.example.profilesync.security.DataMinimizationHelper;
import com.example.profilesync.security.SessionManager;
import com.example.profilesync.sync.ProfileSyncManager;

/**
 * ViewModel for the user profile form.
 * - All data input is sanitized before storage/transmission.
 * - Sync is triggered only by explicit user action (button clicks).
 * - No "request-all-on-launch" — each permission request is tied to a user-initiated feature.
 */
public class UserProfileViewModel extends AndroidViewModel {

    private final ProfileSyncManager syncManager;
    private final SessionManager sessionManager;
    private final SecurePreferences securePrefs;

    // UI state (observed by Activity)
    private String displayName = "";
    private String email = "";
    private String bio = "";
    private boolean isSyncing = false;
    private String statusMessage = "";

    public UserProfileViewModel(@NonNull Application application) {
        super(application);
        this.syncManager = new ProfileSyncManager(application);
        this.sessionManager = SessionManager.getInstance(application);
        this.securePrefs = SecurePreferences.getInstance(application);

        // Wire sync callbacks
        syncManager.setSyncListener(new ProfileSyncManager.SyncListener() {
            @Override
            public void onSyncStarted() {
                isSyncing = true;
            }

            @Override
            public void onSyncComplete(int profilesSynced) {
                isSyncing = false;
                statusMessage = "Profile synced successfully";
            }

            @Override
            public void onSyncError(String message) {
                isSyncing = false;
                statusMessage = DataMinimizationHelper.redactPii(message);
            }
        });

        // Load existing profile from local db if available
        loadExistingProfile();
    }

    // ---------- Getters for UI binding ----------

    public String getDisplayName() {
        return displayName;
    }

    public String getEmail() {
        return email;
    }

    public String getBio() {
        return bio;
    }

    public boolean isSyncing() {
        return isSyncing;
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    // ---------- Setters with sanitization ----------

    public void setDisplayName(String displayName) {
        this.displayName = DataMinimizationHelper.sanitizeInput(displayName);
    }

    public void setEmail(String email) {
        this.email = DataMinimizationHelper.sanitizeInput(email);
    }

    public void setBio(String bio) {
        this.bio = DataMinimizationHelper.sanitizeInput(bio);
    }

    // ---------- User-initiated actions ----------

    /**
     * Save profile and sync — triggered by "Save" button press.
     */
    public void onSaveClicked() {
        String userId = sessionManager.getCurrentUserId();
        if (userId == null) {
            statusMessage = "No active session — please log in";
            return;
        }

        UserProfile profile = new UserProfile();
        profile.setId(userId);
        profile.setDisplayName(displayName);
        profile.setEmail(email);
        profile.setBio(bio);

        syncManager.saveAndSync(profile);
    }

    /**
     * Pull-to-refresh — triggered by user swipe.
     */
    public void onRefreshRequested() {
        String userId = sessionManager.getCurrentUserId();
        if (userId != null) {
            syncManager.fetchLatest(userId);
        }
    }

    /**
     * Full sync — triggered by "Sync Now" button.
     */
    public void onSyncNowClicked() {
        syncManager.syncNow();
    }

    /**
     * Logout — triggered by user menu action.
     */
    public void onLogoutClicked() {
        sessionManager.logout();
        clearForm();
        statusMessage = "Logged out — all local data cleared";
    }

    // ---------- Internal ----------

    private void loadExistingProfile() {
        String userId = sessionManager.getCurrentUserId();
        if (userId != null) {
            // Repository is accessed on the sync executor for consistency
            // For immediate UI, the activity can call getLocalProfile synchronously
        }
    }

    private void clearForm() {
        displayName = "";
        email = "";
        bio = "";
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        // No cleanup needed — sync executor manages its own lifecycle
    }
}
