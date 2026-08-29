package com.example.securesession;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricPrompt;
import androidx.fragment.app.FragmentActivity;

import com.example.securesession.security.SecurityManager;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.UUID;

/**
 * Manages the user session, handling login, logout, and secure token storage.
 */
public class SessionManager {

    private static final String TAG = "SessionManager";
    private static final String KEY_SESSION_TOKEN = "session_token";
    private final Context context;

    public SessionManager(Context context) {
        this.context = context.getApplicationContext();
    }

    /**
     * Simulates a login by generating and storing a new session token.
     * GUIDELINE: Limit credential scope by using short-lived or task-specific tokens.
     * This token is stored encrypted and is cleared on logout.
     */
    public void login() {
        try {
            String token = UUID.randomUUID().toString();
            SharedPreferences prefs = SecurityManager.getEncryptedSharedPreferences(context);
            prefs.edit().putString(KEY_SESSION_TOKEN, token).apply();
            SecurityManager.log(TAG, "User logged in. Session token stored securely.");
        } catch (GeneralSecurityException | IOException e) {
            // Handle exceptions appropriately in a production app
            SecurityManager.log(TAG, "Failed to store session token: " + e.getMessage());
            throw new RuntimeException("Could not access secure storage", e);
        }
    }

    /**
     * GUIDELINE: Trigger credential and session cleanup on logout.
     * This method clears the session token from secure storage.
     */
    public void logout() {
        try {
            SharedPreferences prefs = SecurityManager.getEncryptedSharedPreferences(context);
            prefs.edit().remove(KEY_SESSION_TOKEN).apply();
            SecurityManager.log(TAG, "User logged out. Session token cleared.");
        } catch (GeneralSecurityException | IOException e) {
            SecurityManager.log(TAG, "Failed to clear session token: " + e.getMessage());
            throw new RuntimeException("Could not access secure storage", e);
        }
    }

    /**
     * Checks if a session token exists, indicating a logged-in state.
     */
    public boolean isLoggedIn() {
        try {
            SharedPreferences prefs = SecurityManager.getEncryptedSharedPreferences(context);
            return prefs.contains(KEY_SESSION_TOKEN);
        } catch (GeneralSecurityException | IOException e) {
            SecurityManager.log(TAG, "Failed to check session state: " + e.getMessage());
            return false;
        }
    }

    /**
     * Asynchronously retrieves the session token, requiring biometric authentication.
     *
     * @param activity The activity context to show the prompt.
     * @param callback The callback to receive the token or an error.
     */
    public void getSessionToken(@NonNull FragmentActivity activity, @NonNull TokenCallback callback) {
        if (!isLoggedIn()) {
            callback.onError("User is not logged in.");
            return;
        }

        BiometricPrompt.AuthenticationCallback biometricCallback = new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                SecurityManager.log(TAG, "Biometric authentication successful.");
                try {
                    // GUIDELINE: Never attempt to access, store, or transmit raw biometric data.
                    // We only use the success callback to proceed with retrieving the data.
                    SharedPreferences prefs = SecurityManager.getEncryptedSharedPreferences(context);
                    String token = prefs.getString(KEY_SESSION_TOKEN, null);
                    if (token != null) {
                        callback.onTokenRetrieved(token);
                    } else {
                        callback.onError("Token not found after authentication.");
                    }
                } catch (GeneralSecurityException | IOException e) {
                    callback.onError("Failed to retrieve token after authentication: " + e.getMessage());
                }
            }

            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
                SecurityManager.log(TAG, "Biometric authentication error: " + errString);
                callback.onError("Authentication error: " + errString);
            }

            @Override
            public void onAuthenticationFailed() {
                super.onAuthenticationFailed();
                SecurityManager.log(TAG, "Biometric authentication failed.");
                callback.onError("Authentication failed.");
            }
        };

        SecurityManager.showBiometricPrompt(activity, biometricCallback);
    }

    public interface TokenCallback {
        void onTokenRetrieved(String token);
        void onError(String errorMessage);
    }
}
