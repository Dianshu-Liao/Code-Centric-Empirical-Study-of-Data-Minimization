package com.secureapi.app;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Service layer that ties token retrieval to API calls.
 *
 * Every call reads the token fresh from encrypted storage,
 * checks for expiry, and only then issues the network request.
 * This ensures short-lived / task-scoped tokens are always
 * current without caching raw credentials in memory.
 */
public final class ApiService {

    private static final String TAG = "ApiService";

    @NonNull
    private final TokenManager tokenManager;

    @NonNull
    private final ApiRepository repository;

    /** Single-threaded executor for network I/O — avoids flooding the remote service. */
    @NonNull
    private final Executor executor = Executors.newSingleThreadExecutor();

    public ApiService(@NonNull TokenManager tokenManager) {
        this.tokenManager = tokenManager;
        this.repository = new ApiRepository();
    }

    /**
     * Callback for API results delivered on the calling thread
     * (callers should post UI updates themselves).
     */
    public interface Callback {
        void onResult(@NonNull ApiRepository.Result result);
    }

    /**
     * Execute an authenticated GET on a background thread.
     *
     * @param endpointUrl The API endpoint (must be https://).
     * @param callback    Delivered on the executor thread — post to main
     *                    thread inside the callback if updating the UI.
     */
    public void callGetEndpoint(@NonNull String endpointUrl,
                                @NonNull Callback callback) {
        executor.execute(() -> {
            String token = tokenManager.getToken();
            if (token == null) {
                if (BuildConfig.LOG_ENABLED && Log.isLoggable(TAG, Log.INFO)) {
                    Log.i(TAG, "No valid token available.");
                }
                callback.onResult(
                        new ApiRepository.Result(-1, null,
                                "No token stored or token expired. Save a token first.")
                );
                return;
            }

            ApiRepository.Result result = repository.executeGetRequest(endpointUrl, token);
            callback.onResult(result);
        });
    }

    /**
     * Execute an authenticated POST on a background thread.
     */
    public void callPostEndpoint(@NonNull String endpointUrl,
                                 @NonNull String jsonBody,
                                 @NonNull Callback callback) {
        executor.execute(() -> {
            String token = tokenManager.getToken();
            if (token == null) {
                if (BuildConfig.LOG_ENABLED && Log.isLoggable(TAG, Log.INFO)) {
                    Log.i(TAG, "No valid token available for POST.");
                }
                callback.onResult(
                        new ApiRepository.Result(-1, null,
                                "No token stored or token expired. Save a token first.")
                );
                return;
            }

            ApiRepository.Result result =
                    repository.executePostRequest(endpointUrl, token, jsonBody);
            callback.onResult(result);
        });
    }

    /**
     * Shut down the executor.  Call from Activity#onDestroy() to
     * release the background thread.
     */
    public void shutdown() {
        // Attempt a graceful shutdown; any queued tasks that haven't
        // started are discarded.
        java.util.concurrent.ExecutorService svc =
                (java.util.concurrent.ExecutorService) executor;
        svc.shutdownNow();
    }
}
