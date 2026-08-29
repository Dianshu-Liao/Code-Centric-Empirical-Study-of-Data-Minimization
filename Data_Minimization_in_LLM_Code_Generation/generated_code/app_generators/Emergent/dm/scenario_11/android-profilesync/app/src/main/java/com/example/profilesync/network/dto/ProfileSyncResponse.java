package com.example.profilesync.network.dto;

import com.google.gson.annotations.SerializedName;

/** Minimal cloud sync response: just the server-side status/version. */
public final class ProfileSyncResponse {

    @SerializedName("status")
    public String status;

    @SerializedName("version")
    public long version;
}
