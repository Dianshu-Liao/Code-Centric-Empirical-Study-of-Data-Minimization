package com.example.sessionguard;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.FragmentActivity;

import com.example.sessionguard.auth.BiometricAuthenticator;
import com.example.sessionguard.session.SessionManager;
import com.example.sessionguard.session.SessionRecord;
import com.example.sessionguard.util.SecureLog;

import javax.crypto.Cipher;

/**
 * Authenticated screen. Verifies a live session on resume and reveals the token only
 * after an explicit, user-initiated biometric authorization.
 *
 * Compliance:
 *  - Revealing the secret is user-initiated and biometric-gated; nothing sensitive is
 *    decrypted on launch.
 *  - Only a redacted preview of the token is shown; the full secret never reaches the UI
 *    or logs.
 *  - Logout triggers a full local cleanup via {@link SessionManager#logout()}.
 */
public class HomeActivity extends FragmentActivity {

    private static final String TAG = "HomeActivity";

    private TextView welcomeView;
    private TextView tokenView;

    private SessionManager sessionManager;
    private BiometricAuthenticator authenticator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        welcomeView = findViewById(R.id.text_welcome);
        tokenView = findViewById(R.id.text_token);
        Button revealButton = findViewById(R.id.button_reveal);
        Button logoutButton = findViewById(R.id.button_logout);

        sessionManager = new SessionManager(this);
        authenticator = new BiometricAuthenticator(this);

        revealButton.setOnClickListener(v -> onRevealClicked());
        logoutButton.setOnClickListener(v -> onLogoutClicked());
    }

    @Override
    protected void onResume() {
        super.onResume();
        SessionRecord record = sessionManager.getActiveSessionRecord();
        if (record == null) {
            // Expired or cleared — return to login without exposing anything.
            goToLogin();
            return;
        }
        welcomeView.setText(getString(R.string.welcome_format, record.username));
    }

    private void onRevealClicked() {
        final SessionRecord record = sessionManager.getActiveSessionRecord();
        if (record == null) {
            goToLogin();
            return;
        }
        try {
            Cipher cipher = sessionManager.newDecryptCipher(record.iv);
            authenticator.authenticate(getString(R.string.biometric_reveal_title), cipher,
                    new BiometricAuthenticator.Callback() {
                        @Override
                        public void onSuccess(@NonNull Cipher authorizedCipher) {
                            try {
                                String token = sessionManager.revealToken(record, authorizedCipher);
                                tokenView.setText(getString(R.string.token_masked_format, mask(token)));
                            } catch (Exception e) {
                                SecureLog.e(TAG, "Reveal failed: " + e.getClass().getSimpleName());
                                tokenView.setText(R.string.error_generic);
                            }
                        }

                        @Override
                        public void onError(@NonNull String message) {
                            tokenView.setText(R.string.error_auth_failed);
                        }

                        @Override
                        public void onCancelled() {
                            // Keep the token hidden.
                        }
                    });
        } catch (Exception e) {
            SecureLog.e(TAG, "Decrypt init failed: " + e.getClass().getSimpleName());
            tokenView.setText(R.string.error_generic);
        }
    }

    /** Show only a redacted preview — never the full secret. */
    private String mask(String token) {
        if (token == null || token.length() <= 8) {
            return "\u2022\u2022\u2022\u2022";
        }
        return token.substring(0, 4) + "\u2026" + token.substring(token.length() - 4);
    }

    private void onLogoutClicked() {
        sessionManager.logout();
        goToLogin();
    }

    private void goToLogin() {
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }

    @Override
    protected void onPause() {
        super.onPause();
        authenticator.cancel();
    }
}
