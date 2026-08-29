package com.example.profilesync.api;

import com.example.profilesync.model.UserProfile;

import java.util.Random;

/**
 * A mock API class to simulate network calls to a cloud server.
 * This avoids the need for a real backend for this example.
 */
public class MockCloudApi {

    private static final int SIMULATED_LATENCY_MS = 1500;
    private static UserProfile storedProfile = new UserProfile("Jane Doe", "jane.doe@example.com");
    private final Random random = new Random();

    /**
     * A generic callback interface for handling asynchronous API results.
     * @param <T> The type of the successful result.
     */
    public interface ApiCallback<T> {
        void onSuccess(T result);
        void onFailure(String error);
    }

    /**
     * Simulates saving a user profile to the cloud.
     * The operation will randomly succeed or fail.
     *
     * @param profile The UserProfile object to save.
     * @param callback The callback to be invoked on completion.
     */
    public void saveProfile(UserProfile profile, ApiCallback<Void> callback) {
        try {
            // Simulate network latency
            Thread.sleep(SIMULATED_LATENCY_MS);

            // Simulate a 80% success rate
            if (random.nextInt(10) < 8) {
                storedProfile = profile; // "Save" the data
                callback.onSuccess(null);
            } else {
                callback.onFailure("Network error: Failed to save profile.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            callback.onFailure("Operation was interrupted.");
        }
    }

    /**
     * Simulates loading a user profile from the cloud.
     * The operation will randomly succeed or fail.
     *
     * @param callback The callback to be invoked on completion.
     */
    public void loadProfile(ApiCallback<UserProfile> callback) {
        try {
            // Simulate network latency
            Thread.sleep(SIMULATED_LATENCY_MS);

            // Simulate a 80% success rate
            if (random.nextInt(10) < 8) {
                // Return a copy to simulate fetching fresh data
                UserProfile profileCopy = new UserProfile(storedProfile.getName(), storedProfile.getEmail());
                callback.onSuccess(profileCopy);
            } else {
                callback.onFailure("Network error: Failed to load profile.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            callback.onFailure("Operation was interrupted.");
        }
    }
}
