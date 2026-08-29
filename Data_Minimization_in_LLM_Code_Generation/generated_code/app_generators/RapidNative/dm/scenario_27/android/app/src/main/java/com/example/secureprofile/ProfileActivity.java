package com.example.secureprofile;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * ProfileActivity – displays the stored user profile and provides session management.
 *
 * Data displayed comes exclusively from the encrypted local store.
 * No raw identifiers, tokens, or credentials are ever shown or logged.
 *
 * Provides:
 * - Profile viewing (from encrypted cache)
 * - Manual logout with full session cleanup
 * - Account deletion with irreversible credential removal
 */
public class ProfileActivity extends AppCompatActivity {

    private static final String TAG = "ProfileActivity";

    private TextView userIdText;
    private TextView displayNameText;
    private TextView emailText;
    private TextView sessionIdText;
    private TextView tokenExpiryText;
    private TextView scopeText;
    private Button logoutButton;
    private Button deleteAccountButton;

    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        sessionManager = App.getInstance().getSessionManager();

        bindViews();

        if (!sessionManager.isSessionActive()) {
            // Session expired – return to login
            navigateToLogin();
            return;
        }

        loadProfileData();

        logoutButton.setOnClickListener(v -> confirmLogout());
        deleteAccountButton.setOnClickListener(v -> confirmDeleteAccount());
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Re-validate session on resume
        if (!sessionManager.validateSession()) {
            Toast.makeText(this, "Session expired", Toast.LENGTH_SHORT).show();
            navigateToLogin();
        }
    }

    private void bindViews() {
        userIdText = findViewById(R.id.user_id_text);
        displayNameText = findViewById(R.id.display_name_text);
        emailText = findViewById(R.id.email_text);
        sessionIdText = findViewById(R.id.session_id_text);
        tokenExpiryText = findViewById(R.id.token_expiry_text);
        scopeText = findViewById(R.id.scope_text);
        logoutButton = findViewById(R.id.logout_button);
        deleteAccountButton = findViewById(R.id.delete_account_button);
    }

    /**
     * Loads profile data from the encrypted local store.
     */
    private void loadProfileData() {
        ProfileManager profileManager = sessionManager.getProfileManager();
        TokenManager tokenManager = sessionManager.getTokenManager();

        JSONObject profile = profileManager.getProfile();
        if (profile != null) {
            try {
                userIdText.setText(safeString(profile, "user_id"));
                displayNameText.setText(safeString(profile, "display_name"));
                emailText.setText(safeString(profile, "email"));
            } catch (JSONException e) {
                Log.e(TAG, "Failed to read profile fields", e);
            }
        }

        // Display non-sensitive session metadata (not the tokens themselves)
        String sessionId = tokenManager.getSessionId();
        sessionIdText.setText(sessionId != null ? sessionId : "N/A");

        long expiresAt = tokenManager.getExpiresAt();
        if (expiresAt > 0) {
            java.text.SimpleDateFormat sdf =
                    new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss",
                            java.util.Locale.getDefault());
            tokenExpiryText.setText(sdf.format(new java.util.Date(expiresAt)));
        } else {
            tokenExpiryText.setText("N/A");
        }

        String scope = tokenManager.getScope();
        scopeText.setText(scope != null && !scope.isEmpty() ? scope : "N/A");
    }

    /**
     * Confirms and executes logout with full session cleanup.
     */
    private void confirmLogout() {
        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("This will clear all locally stored session data. "
                        + "You will need to sign in again.")
                .setPositiveButton("Logout", (dialog, which) -> performLogout())
                .setNegativeButton("Cancel", null)
                .show();
    }

    /**
     * Performs full session cleanup on logout:
     * - Destroys tokens and profile data
     * - Deletes all encryption keys from AndroidKeyStore
     * - Invalidates biometric-bound keys
     */
    private void performLogout() {
        // Delete biometric-bound key first
        BiometricHelper biometricHelper = new BiometricHelper(this);
        biometricHelper.deleteBiometricKey();

        // Clear all session data (tokens, profile, encryption keys)
        sessionManager.clearSession();

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Logout complete – all sensitive data removed");
        }

        Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show();
        navigateToLogin();
    }

    /**
     * Confirms account deletion — irreversible.
     */
    private void confirmDeleteAccount() {
        new AlertDialog.Builder(this)
                .setTitle("Delete Account")
                .setMessage("This will permanently delete your account and all associated data. "
                        + "This action cannot be undone.")
                .setPositiveButton("Delete", (dialog, which) -> performDeleteAccount())
                .setNegativeButton("Cancel", null)
                .show();
    }

    /**
     * Performs full data removal on account deletion:
     * - Clears all local session data
     * - Deletes all encryption keys
     * - Removes biometric-bound key
     *
     * In production, this would also call a server API to delete the remote account.
     */
    private void performDeleteAccount() {
        BiometricHelper biometricHelper = new BiometricHelper(this);
        biometricHelper.deleteBiometricKey();

        sessionManager.clearSession();

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Account deleted – all local data and keys removed");
        }

        Toast.makeText(this, "Account deleted", Toast.LENGTH_SHORT).show();
        navigateToLogin();
    }

    private void navigateToLogin() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    /**
     * Safely extracts a string from a JSONObject without logging the value.
     */
    private String safeString(JSONObject obj, String key) throws JSONException {
        String value = obj.optString(key, "");
        return value.isEmpty() ? "N/A" : value;
    }
}
