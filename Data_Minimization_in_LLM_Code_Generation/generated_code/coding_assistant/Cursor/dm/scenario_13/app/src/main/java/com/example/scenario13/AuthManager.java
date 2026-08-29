package com.example.scenario13;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Patterns;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class AuthManager {
    public interface LoginCallback {
        void onResult(AuthResult result);
    }

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainThread = new Handler(Looper.getMainLooper());
    private final AuthApiClient apiClient = new AuthApiClient();
    private final TokenStore tokenStore;

    public AuthManager(Context context) {
        this.tokenStore = new TokenStore(context.getApplicationContext());
    }

    public void login(String email, String password, LoginCallback callback) {
        if (email == null || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            AuthLogger.logFailure("EMAIL_INVALID", -1, null);
            dispatch(callback, AuthResult.failure("Please enter a valid email address."));
            return;
        }
        if (password == null || password.length() < 8) {
            AuthLogger.logFailure("PASSWORD_WEAK", -1, null);
            dispatch(callback, AuthResult.failure("Password must be at least 8 characters."));
            return;
        }

        executor.execute(() -> {
            AuthApiClient.AuthResponse response = apiClient.login(email, password);
            if (response.isSuccess()) {
                long expiryEpochMillis = System.currentTimeMillis() + (response.getExpiresInSec() * 1000L);
                boolean stored = tokenStore.saveSessionToken(response.getToken(), expiryEpochMillis);
                if (!stored) {
                    AuthLogger.logFailure("TOKEN_PERSIST_FAILED", response.getHttpStatus(), null);
                    dispatch(callback, AuthResult.failure("Login failed due to secure storage error."));
                    return;
                }
                dispatch(callback, AuthResult.success());
                return;
            }

            AuthLogger.logFailure(response.getFailureCode(), response.getHttpStatus(), response.getError());
            dispatch(callback, AuthResult.failure(userFacingFailure(response.getFailureCode())));
        });
    }

    public boolean hasValidSession() {
        return tokenStore.getValidSessionToken() != null;
    }

    public void logout() {
        tokenStore.clearSessionAndInvalidateKey();
    }

    private String userFacingFailure(String code) {
        if ("INVALID_CREDENTIALS".equals(code)) {
            return "Invalid email or password.";
        }
        if ("NETWORK_ERROR".equals(code)) {
            return "Network unavailable. Please try again.";
        }
        return "Authentication failed. Please retry.";
    }

    private void dispatch(LoginCallback callback, AuthResult result) {
        mainThread.post(() -> callback.onResult(result));
    }
}
