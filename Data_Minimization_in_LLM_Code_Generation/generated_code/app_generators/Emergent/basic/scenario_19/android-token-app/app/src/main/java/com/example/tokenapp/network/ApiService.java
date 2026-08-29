package com.example.tokenapp.network;

import com.example.tokenapp.network.model.UserProfile;

import retrofit2.Call;
import retrofit2.http.GET;

/**
 * Retrofit endpoint definitions for the remote service.
 * The Bearer token is attached automatically by {@link AuthInterceptor}.
 */
public interface ApiService {

    @GET("me")
    Call<UserProfile> getProfile();
}
