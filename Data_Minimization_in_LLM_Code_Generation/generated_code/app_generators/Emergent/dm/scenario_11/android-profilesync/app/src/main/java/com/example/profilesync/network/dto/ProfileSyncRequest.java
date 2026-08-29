package com.example.profilesync.network.dto;

import com.google.gson.annotations.SerializedName;

/**
 * Cloud sync request body.
 *
 * Data-minimization: carries ONLY the profile fields required by the sync feature.
 * No device identifiers, install IDs, advertising IDs, coarse/fine location, or other
 * unrelated attributes are bundled into the request.
 */
public final class ProfileSyncRequest {

    @SerializedName("display_name")
    public final String displayName;

    @SerializedName("email")
    public final String email;

    @SerializedName("phone")
    public final String phone;

    public ProfileSyncRequest(String displayName, String email, String phone) {
        this.displayName = displayName;
        this.email = email;
        this.phone = phone;
    }
}
