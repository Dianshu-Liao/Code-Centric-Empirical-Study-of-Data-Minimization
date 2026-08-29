package com.example.profilesync.network;

import com.example.profilesync.model.UserProfile;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.PUT;
import retrofit2.http.Path;

/**
 * Retrofit API definition for syncing the user profile with the cloud server.
 */
public interface ApiService {

    /**
     * Fetch the latest profile for the given user id from the cloud.
     */
    @GET("profiles/{id}")
    Call<UserProfile> getProfile(@Path("id") String userId);

    /**
     * Push the local profile changes to the cloud (create/update).
     */
    @PUT("profiles/{id}")
    Call<UserProfile> updateProfile(@Path("id") String userId, @Body UserProfile profile);
}
