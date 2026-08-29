package com.securelogin;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;

/**
 * Login screen supporting:
 * - Manual username/password login with local encrypted storage.
 * - Automatic sign-in via valid session token.
 * - Biometric authentication via BiometricPrompt.
 *
 * Data minimization compliance:
 * - Biometric prompt shown only on explicit user button press.
 * - No raw user input logged in production.
 * - Biometric session cancelled in onPause().
 * - Permission (USE_BIOMETRIC) requested only when biometric button pressed.
 */
public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "LoginActivity";

    private EditText usernameInput;
    private EditText passwordInput;
    private Button loginButton;
    private Button biometricLoginButton;
    private ProgressBar progressBar;
    private TextView statusText;

    private CredentialsManager credentialsManager;
    private SessionManager sessionManager;
    private DatabaseHelper databaseHelper;
    private BiometricHelper biometricHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        credentialsManager = new CredentialsManager(this);
        sessionManager = new SessionManager(this);
        databaseHelper = new DatabaseHelper(this);

        bindViews();

        // Check for existing valid session → auto-sign-in
        if (sessionManager.hasValidSession()) {
            navigateToMain();
            return;
        }

        // Check for stored credentials → offer biometric unlock
        updateBiometricButtonVisibility();

        loginButton.setOnClickListener(v -> onLoginClicked());
        biometricLoginButton.setOnClickListener(v -> onBiometricLoginClicked());
    }

    private void bindViews() {
        usernameInput = findViewById(R.id.username_input);
        passwordInput = findViewById(R.id.password_input);
        loginButton = findViewById(R.id.login_button);
        biometricLoginButton = findViewById(R.id.biometric_login_button);
        progressBar = findViewById(R.id.progress_bar);
        statusText = findViewById(R.id.status_text);
    }

    /**
     * Manual login with username and password.
     * Triggered by user pressing the login button.
     */
    private void onLoginClicked() {
        String username = usernameInput.getText().toString().trim();
        String password = passwordInput.getText().toString();

        if (TextUtils.isEmpty(username) || TextUtils.isEmpty(password)) {
            statusText.setText(R.string.error_empty_fields);
            return;
        }

        setLoading(true);
        statusText.setText("");

        // Generate encryption key in AndroidKeyStore (no user auth binding for password login)
        CryptoHelper.generateKey(false);

        // Store encrypted credentials locally
        credentialsManager.storeCredentials(username, password);

        // Create session
        sessionManager.createSession(username);

        // Record login
        databaseHelper.recordLogin(username);

        setLoading(false);

        navigateToMain();
    }

    /**
     * Biometric login — decrypts stored credentials after biometric verification.
     * Triggered by user pressing the biometric login button.
     */
    private void onBiometricLoginClicked() {
        if (!BiometricHelper.isBiometricAvailable(this)) {
            Toast.makeText(this, R.string.biometric_not_available, Toast.LENGTH_SHORT).show();
            return;
        }

        biometricHelper = new BiometricHelper(this, new BiometricHelper.BiometricCallback() {
            @Override
            public void onBiometricSuccess() {
                // Biometric verified — decrypt and load stored credentials
                CredentialsManager.Credentials creds = credentialsManager.getCredentials();
                if (creds != null) {
                    // Auto-fill fields for display (never logged)
                    usernameInput.setText(creds.username);
                    passwordInput.setText(creds.password);

                    // Create new session
                    sessionManager.createSession(creds.username);
                    databaseHelper.recordLogin(creds.username);

                    navigateToMain();
                } else {
                    statusText.setText(R.string.error_no_stored_credentials);
                }
            }

            @Override
            public void onBiometricError(String errorMessage) {
                statusText.setText(errorMessage);
            }

            @Override
            public void onBiometricFailed() {
                statusText.setText(R.string.biometric_failed);
            }
        });

        biometricHelper.authenticate(
                getString(R.string.biometric_title),
                getString(R.string.biometric_subtitle),
                null
        );
    }

    /**
     * Updates biometric button visibility based on stored credentials and device capability.
     */
    private void updateBiometricButtonVisibility() {
        boolean hasCreds = credentialsManager.hasValidCredentials();
        boolean hasBiometric = BiometricHelper.isBiometricAvailable(this);
        biometricLoginButton.setVisibility(hasCreds && hasBiometric ? View.VISIBLE : View.GONE);
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        loginButton.setEnabled(!loading);
        biometricLoginButton.setEnabled(!loading);
        usernameInput.setEnabled(!loading);
        passwordInput.setEnabled(!loading);
    }

    private void navigateToMain() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel biometric session to prevent stale authentication state
        if (biometricHelper != null) {
            biometricHelper.cancelAuthentication();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateBiometricButtonVisibility();
    }
}
