package com.syncprofile.app.network;

import com.syncprofile.app.data.UserProfile;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.PUT;
import retrofit2.http.Path;

public interface ApiService {

    @GET("api/profile/{userId}")
    Call<ApiResponse> getProfile(@Path("userId") String userId);

    @PUT("api/profile/upsert")
    Call<ApiResponse> upsertProfile(@Body UserProfile profile);

    @PUT("api/profile/{userId}")
    Call<ApiResponse> updateProfile(@Path("userId") String userId, @Body UserProfile profile);
}
