package com.example.profilesync.network;

import com.example.profilesync.network.dto.ProfileSyncRequest;
import com.example.profilesync.network.dto.ProfileSyncResponse;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.PUT;

/**
 * Cloud profile API.
 *
 * Data-minimization: the endpoint path is generic ("v1/profile") and contains NO PII or user
 * identifier. The server resolves the user from the short-lived bearer token, so no identifiers
 * appear in the URL/query string (which could otherwise leak via logs, proxies, or history).
 */
public interface ProfileApi {

    @PUT("v1/profile")
    Call<ProfileSyncResponse> syncProfile(
            @Header("Authorization") String bearerToken,
            @Body ProfileSyncRequest body);
}
