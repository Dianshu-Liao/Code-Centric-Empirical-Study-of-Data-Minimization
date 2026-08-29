package com.example.profilesync.data.remote;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Query;

/**
 * Retrofit API interface.
 * Endpoints transmit only the data strictly required by each feature.
 * No PII is bundled into unrelated requests.
 */
public interface ApiService {

    /**
     * Upload profile to cloud. Payload contains only changed fields.
     */
    @POST("api/v1/profile/sync")
    Call<ProfileApiResponse> syncProfile(@Body ProfileApiResponse.ProfilePayload payload);

    /**
     * Fetch the latest profile from cloud.
     * @param profileId  scoped identifier (not a hardware ID)
     * @param since      timestamp — server returns only rows updated after this time
     */
    @GET("api/v1/profile")
    Call<ProfileApiResponse> getProfile(
            @Query("id") String profileId,
            @Query("since") long since
    );

    /**
     * Delete profile from cloud (account deletion flow).
     */
    @POST("api/v1/profile/delete")
    Call<ProfileApiResponse> deleteProfile(@Query("id") String profileId);
}
