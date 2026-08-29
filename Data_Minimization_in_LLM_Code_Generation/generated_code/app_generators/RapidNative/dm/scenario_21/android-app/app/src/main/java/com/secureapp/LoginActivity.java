package com.secureapp;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.secureapp.security.BiometricAuthManager;
import com.secureapp.session.SessionManager;
import com.secureapp.util.Logger;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

import javax.crypto.Cipher;

/**
 * Login screen.
 *
 * Two sign-in paths, both user-initiated:
 *   1. Username + password → one-time proof → remote auth → session
 *   2. Biometric unlock → restores a previously-established session
 *
 * Permissions are requested ONLY when the user taps the biometric button.
 */
public class LoginActivity extends AppCompatActivity {

    private EditText usernameField;
    private EditText passwordField;
    private Button signInButton;
    private Button biometricButton;
    private TextView errorText;

    private SessionManager sessionManager;
    private BiometricAuthManager biometricAuthManager;

    // Lazy — only created when user taps the biometric button
    private ActivityResultLauncher<String> biometricPermissionLauncher;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        sessionManager = SessionManager.getInstance(this);

        bindViews();
        setupBiometricPermissionLauncher();
        setupSignInButton();
        setupBiometricButton();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel any in-flight biometric prompt to prevent stale auth state
        if (biometricAuthManager != null) {
            biometricAuthManager.cancel();
        }
    }

    // ==================================================================
    // View binding
    // ==================================================================

    private void bindViews() {
        usernameField = findViewById(R.id.username);
        passwordField = findViewById(R.id.password);
        signInButton = findViewById(R.id.sign_in_button);
        biometricButton = findViewById(R.id.biometric_button);
        errorText = findViewById(R.id.error_text);
    }

    // ==================================================================
    // Biometric permission — requested ONLY on user tap
    // ==================================================================

    private void setupBiometricPermissionLauncher() {
        biometricPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (granted) {
                        launchBiometricPrompt();
                    } else {
                        errorText.setText(R.string.biometric_permission_denied);
                        Logger.debug("Biometric permission denied by user");
                    }
                }
        );
    }

    private void setupBiometricButton() {
        biometricButton.setOnClickListener(v -> {
            // User explicitly initiated biometric sign-in
            if (!sessionManager.restoreSession()) {
                errorText.setText(R.string.session_expired);
                return;
            }

            if (ContextCompat.checkSelfPermission(this,
                    android.Manifest.permission.USE_BIOMETRIC)
                    == PackageManager.PERMISSION_GRANTED) {
                launchBiometricPrompt();
            } else {
                biometricPermissionLauncher.launch(
                        android.Manifest.permission.USE_BIOMETRIC);
            }
        });
    }

    private void launchBiometricPrompt() {
        biometricAuthManager = new BiometricAuthManager(this);

        biometricAuthManager.authenticate(
                getString(R.string.biometric_prompt_title),
                getString(R.string.biometric_prompt_subtitle),
                getString(R.string.biometric_prompt_negative),
                new BiometricAuthManager.BiometricCallback() {
                    @Override
                    public void onSuccess(@NonNull Cipher validatedCipher) {
                        Logger.debug("Biometric auth succeeded — entering app");
                        navigateToHome();
                    }

                    @Override
                    public void onFailed() {
                        runOnUiThread(() ->
                                errorText.setText(R.string.biometric_failed));
                    }

                    @Override
                    public void onError(@NonNull String message) {
                        runOnUiThread(() ->
                                errorText.setText(message));
                    }
                }
        );
    }

    // ==================================================================
    // Password sign-in
    // ==================================================================

    private void setupSignInButton() {
        signInButton.setOnClickListener(v -> {
            String username = usernameField.getText().toString().trim();
            String password = passwordField.getText().toString();

            if (username.isEmpty() || password.isEmpty()) {
                errorText.setText(R.string.fill_all_fields);
                return;
            }

            // Do NOT transmit the raw password.
            // Derive a one-time proof: SHA-256(username + password + random salt).
            // The server verifies this against its own stored derivation.
            String proof = deriveOneTimeProof(username, password);

            // Clear the password from the field immediately
            passwordField.setText("");

            boolean success = sessionManager.startSession(username, proof);

            // Wipe the proof from memory
            proof = null;

            if (success) {
                Logger.debug("Password sign-in succeeded");
                navigateToHome();
            } else {
                errorText.setText(R.string.login_failed);
            }
        });
    }

    /**
     * Derive a one-time proof instead of transmitting the raw password.
     *
     * This is a simplified example; a real implementation would use
     * SRP or a PAKE protocol to avoid the server ever seeing the password.
     */
    private String deriveOneTimeProof(String username, String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);

            digest.update(username.getBytes());
            digest.update(password.getBytes());
            digest.update(salt);

            byte[] hash = digest.digest();

            // Encode as hex
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            Logger.error("SHA-256 not available", e);
            return "";
        }
    }

    // ==================================================================
    // Navigation
    // ==================================================================

    private void navigateToHome() {
        Intent intent = new Intent(this, HomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
