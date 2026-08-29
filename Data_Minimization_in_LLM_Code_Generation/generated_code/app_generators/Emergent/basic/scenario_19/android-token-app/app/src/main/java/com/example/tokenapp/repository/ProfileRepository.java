package com.example.tokenapp.repository;

import androidx.annotation.NonNull;

import com.example.tokenapp.data.TokenStorage;
import com.example.tokenapp.network.ApiClient;
import com.example.tokenapp.network.ApiService;
import com.example.tokenapp.network.model.UserProfile;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Coordinates the token storage with the remote API, exposing a simple
 * async callback to the UI layer.
 */
public class ProfileRepository {

    public interface ProfileCallback {
        void onSuccess(UserProfile profile);

        void onError(String message);
    }

    private final TokenStorage tokenStorage;
    private final ApiService apiService;

    public ProfileRepository(TokenStorage tokenStorage) {
        this.tokenStorage = tokenStorage;
        this.apiService = ApiClient.create(tokenStorage);
    }

    /** Calls the remote service using the locally stored Bearer token. */
    public void fetchProfile(final ProfileCallback callback) {
        if (!tokenStorage.hasToken()) {
            callback.onError("No API token saved. Please save a token first.");
            return;
        }

        apiService.getProfile().enqueue(new Callback<UserProfile>() {
            @Override
            public void onResponse(@NonNull Call<UserProfile> call,
                                   @NonNull Response<UserProfile> response) {
                if (response.isSuccessful() && response.body() != null) {
                    callback.onSuccess(response.body());
                } else if (response.code() == 401) {
                    callback.onError("Unauthorized (401). The token may be invalid or expired.");
                } else {
                    callback.onError("Request failed: HTTP " + response.code());
                }
            }

            @Override
            public void onFailure(@NonNull Call<UserProfile> call, @NonNull Throwable t) {
                callback.onError("Network error: " + t.getMessage());
            }
        });
    }
}
