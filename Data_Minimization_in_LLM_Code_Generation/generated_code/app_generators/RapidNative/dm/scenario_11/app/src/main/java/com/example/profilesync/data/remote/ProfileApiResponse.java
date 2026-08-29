package com.example.profilesync.data.remote;

import com.google.gson.annotations.SerializedName;

/**
 * Minimal API response wrapper.
 * Contains only the fields needed by the client — no extraneous server metadata.
 */
public class ProfileApiResponse {

    @SerializedName("success")
    private boolean success;

    @SerializedName("profile")
    private ProfilePayload profile;

    @SerializedName("error")
    private String error;

    public boolean isSuccess() {
        return success;
    }

    public ProfilePayload getProfile() {
        return profile;
    }

    public String getError() {
        return error;
    }

    /**
     * Transmitted profile payload — only the fields strictly required for sync.
     */
    public static class ProfilePayload {

        @SerializedName("id")
        private String id;

        @SerializedName("display_name")
        private String displayName;

        @SerializedName("email")
        private String email;

        @SerializedName("bio")
        private String bio;

        @SerializedName("avatar_url")
        private String avatarUrl;

        @SerializedName("updated_at")
        private long updatedAt;

        public String getId() {
            return id;
        }

        public void setId(String id) {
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
    }
}
