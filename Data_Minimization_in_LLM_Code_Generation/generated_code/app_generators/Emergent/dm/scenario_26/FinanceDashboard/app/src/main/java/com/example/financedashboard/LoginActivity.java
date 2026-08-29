package com.example.financedashboard;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentActivity;

import com.example.financedashboard.auth.BiometricAuthManager;
import com.example.financedashboard.auth.SessionManager;
import com.example.financedashboard.crypto.CryptoManager;
import com.example.financedashboard.util.SecureLog;

import java.security.SecureRandom;

import javax.crypto.Cipher;

/**
 * Entry point.
 * Compliance notes:
 * - No permissions are requested on launch (no "request-all-on-launch" strategy).
 * - The USE_BIOMETRIC-backed prompt is shown ONLY in response to an explicit
 *   user tap on "Unlock" (permission use tied to a user-initiated callback).
 */
public class LoginActivity extends FragmentActivity {

    private static final String TAG = "LoginActivity";

    private BiometricAuthManager biometricAuthManager;
    private SessionManager sessionManager;
    private TextView statusView;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        biometricAuthManager = new BiometricAuthManager(this);
        sessionManager = new SessionManager(this);
        statusView = findViewById(R.id.login_status);

        Button unlockButton = findViewById(R.id.unlock_button);
        // Permission-gated feature is bound to an explicit user action.
        unlockButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startUnlock();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sessionManager.isSessionValid()) {
            goToDashboard();
        }
    }

    private void startUnlock() {
        if (!biometricAuthManager.canAuthenticate()) {
            statusView.setText(R.string.biometric_unavailable);
            return;
        }
        try {
            Cipher cipher = CryptoManager.newSessionEncryptCipher();
            biometricAuthManager.authenticate(cipher, new BiometricAuthManager.AuthCallback() {
                @Override
                public void onAuthSucceeded(Cipher cipher) {
                    // Issue a fresh, short-lived, task-specific session token.
                    sessionManager.startSession(generateSessionToken());
                    goToDashboard();
                }

                @Override
                public void onAuthError(String message) {
                    statusView.setText(R.string.auth_failed);
                    SecureLog.d(TAG, "Authentication error path");
                }
            });
        } catch (Exception e) {
            statusView.setText(R.string.auth_failed);
            SecureLog.e(TAG, "Unlock initialization failed");
        }
    }

    private String generateSessionToken() {
        byte[] random = new byte[32];
        new SecureRandom().nextBytes(random);
        StringBuilder sb = new StringBuilder();
        for (byte b : random) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    private void goToDashboard() {
        startActivity(new Intent(this, DashboardActivity.class));
        finish();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel any ongoing biometric session to prevent stale auth state.
        biometricAuthManager.cancel();
    }
}
