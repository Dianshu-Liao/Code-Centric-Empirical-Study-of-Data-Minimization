package com.example.profileapp.auth;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.example.profileapp.model.AuthToken;
import com.example.profileapp.model.UserProfile;

import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Simulated authentication backend. In a real app this would call your REST
 * API; here it validates credentials off the main thread and returns a
 * {@link UserProfile} together with freshly minted {@link AuthToken}s.
 */
public class AuthService {

    public interface Callback {
        void onSuccess(UserProfile profile, AuthToken token);

        void onError(String message);
    }

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public void login(@NonNull final String username,
                      @NonNull final String password,
                      @NonNull final Callback callback) {
        executor.execute(() -> {
            try {
                // Simulate network latency.
                Thread.sleep(600);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }

            if (username.trim().isEmpty() || password.trim().isEmpty()) {
                post(() -> callback.onError("Username and password are required"));
                return;
            }

            if (password.length() < 4) {
                post(() -> callback.onError("Invalid credentials"));
                return;
            }

            UserProfile profile = new UserProfile(
                    UUID.randomUUID().toString(),
                    username,
                    "Demo User",
                    username + "@example.com",
                    "+1 555 010 0000",
                    null
            );

            long expiry = System.currentTimeMillis() + TimeUnit.HOURS.toMillis(24);
            AuthToken token = new AuthToken(
                    "access-" + UUID.randomUUID(),
                    "refresh-" + UUID.randomUUID(),
                    "Bearer",
                    expiry
            );

            post(() -> callback.onSuccess(profile, token));
        });
    }

    private void post(Runnable runnable) {
        mainHandler.post(runnable);
    }
}
