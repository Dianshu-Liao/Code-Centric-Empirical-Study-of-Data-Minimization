package com.example.profilesync.data.model;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import com.google.gson.annotations.SerializedName;

/**
 * User profile entity stored locally and synced with cloud.
 * Only strictly necessary fields are included — no PII beyond what the feature requires.
 */
@Entity(tableName = "user_profiles")
public class UserProfile {

    @PrimaryKey
    @NonNull
    @SerializedName("id")
    @ColumnInfo(name = "id")
    private String id;

    @SerializedName("display_name")
    @ColumnInfo(name = "display_name")
    private String displayName;

    @SerializedName("email")
    @ColumnInfo(name = "email")
    private String email;

    @SerializedName("bio")
    @ColumnInfo(name = "bio")
    private String bio;

    @SerializedName("avatar_url")
    @ColumnInfo(name = "avatar_url")
    private String avatarUrl;

    @SerializedName("updated_at")
    @ColumnInfo(name = "updated_at")
    private long updatedAt;

    @SerializedName("sync_status")
    @ColumnInfo(name = "sync_status")
    private int syncStatus; // 0 = synced, 1 = pending, 2 = conflict

    public UserProfile() {
        this.id = "";
        this.syncStatus = 0;
        this.updatedAt = System.currentTimeMillis();
    }

    // --- Getters & Setters ---

    @NonNull
    public String getId() {
        return id;
    }

    public void setId(@NonNull String id) {
        this.id = id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }

    public int getSyncStatus() {
        return syncStatus;
    }

    public void setSyncStatus(int syncStatus) {
        this.syncStatus = syncStatus;
    }
}
