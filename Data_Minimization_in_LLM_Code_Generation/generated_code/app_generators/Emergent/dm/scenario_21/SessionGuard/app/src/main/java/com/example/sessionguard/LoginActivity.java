package com.example.sessionguard;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.FragmentActivity;

import com.example.sessionguard.auth.BiometricAuthenticator;
import com.example.sessionguard.session.SessionManager;
import com.example.sessionguard.util.SecureLog;

import javax.crypto.Cipher;

/**
 * Entry screen. Local credential check, then biometric-gated encryption of a session token.
 *
 * Compliance:
 *  - No permission-gated work runs on launch. The biometric prompt (and thus the only
 *    declared permission's use) is triggered strictly by the user tapping "Sign in".
 *  - The password is validated locally, never stored, never logged.
 */
public class LoginActivity extends FragmentActivity {

    private static final String TAG = "LoginActivity";

    private EditText usernameInput;
    private EditText passwordInput;
    private TextView statusView;

    private SessionManager sessionManager;
    private BiometricAuthenticator authenticator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        usernameInput = findViewById(R.id.input_username);
        passwordInput = findViewById(R.id.input_password);
        statusView = findViewById(R.id.text_status);
        Button loginButton = findViewById(R.id.button_login);

        sessionManager = new SessionManager(this);
        authenticator = new BiometricAuthenticator(this);

        // User-initiated: this is the only trigger for the biometric/crypto flow.
        loginButton.setOnClickListener(v -> onLoginClicked());
    }

    private void onLoginClicked() {
        final String username = usernameInput.getText().toString().trim();
        final String password = passwordInput.getText().toString();

        // Minimal local validation. Password is used only here and immediately discarded.
        if (TextUtils.isEmpty(username) || password.length() < 6) {
            statusView.setText(R.string.error_invalid_input);
            return;
        }
        if (!BiometricAuthenticator.canAuthenticate(this)) {
            statusView.setText(R.string.error_no_biometric);
            return;
        }

        final String sessionToken = sessionManager.mintSessionToken();

        try {
            Cipher cipher = sessionManager.newEncryptCipher();
            authenticator.authenticate(getString(R.string.biometric_login_title), cipher,
                    new BiometricAuthenticator.Callback() {
                        @Override
                        public void onSuccess(@NonNull Cipher authorizedCipher) {
                            try {
                                sessionManager.persistSession(username, sessionToken, authorizedCipher);
                                SecureLog.d(TAG, "Session secured."); // no PII, no secret
                                startActivity(new Intent(LoginActivity.this, HomeActivity.class));
                                finish();
                            } catch (Exception e) {
                                SecureLog.e(TAG, "Persist failed: " + e.getClass().getSimpleName());
                                statusView.setText(R.string.error_generic);
                            }
                        }

                        @Override
                        public void onError(@NonNull String message) {
                            statusView.setText(R.string.error_auth_failed);
                        }

                        @Override
                        public void onCancelled() {
                            statusView.setText(R.string.error_auth_cancelled);
                        }
                    });
        } catch (Exception e) {
            SecureLog.e(TAG, "Cipher init failed: " + e.getClass().getSimpleName());
            statusView.setText(R.string.error_generic);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Drop any in-flight biometric session to avoid stale authentication state.
        authenticator.cancel();
    }
}
