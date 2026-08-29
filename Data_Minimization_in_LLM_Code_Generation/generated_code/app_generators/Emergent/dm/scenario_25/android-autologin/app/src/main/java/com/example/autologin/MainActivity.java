package com.example.autologin;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.FragmentActivity;

import com.example.autologin.model.Credentials;
import com.example.autologin.security.BiometricAuthHelper;
import com.example.autologin.security.CredentialCryptoManager;
import com.example.autologin.security.CredentialStore;
import com.example.autologin.util.SecureLog;

import javax.crypto.Cipher;

/**
 * Launcher / router.
 *
 * <p>If a valid (non-expired) encrypted credential blob exists, it offers an
 * auto sign-in path. The biometric prompt is only triggered by the user
 * tapping "Sign in" — NOT automatically in {@code onCreate} — so we never
 * issue a "request-on-launch" authentication.</p>
 */
public class MainActivity extends FragmentActivity {

    private CredentialCryptoManager cryptoManager;
    private CredentialStore credentialStore;
    private BiometricAuthHelper biometricAuthHelper;

    private View autoLoginPanel;
    private TextView statusView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        cryptoManager = new CredentialCryptoManager();
        credentialStore = new CredentialStore(this, cryptoManager);
        biometricAuthHelper = new BiometricAuthHelper(this);

        autoLoginPanel = findViewById(R.id.auto_login_panel);
        statusView = findViewById(R.id.status_text);

        Button signInButton = findViewById(R.id.auto_sign_in_button);
        Button manualButton = findViewById(R.id.manual_login_button);

        // User-triggered auto sign-in (biometric prompt fired only on tap).
        signInButton.setOnClickListener(v -> startAutoSignIn());
        manualButton.setOnClickListener(v -> goToLogin());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshState();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel any stale biometric session when leaving the screen.
        biometricAuthHelper.cancel();
    }

    private void refreshState() {
        boolean hasCreds = credentialStore.hasValidCredentials();
        if (hasCreds) {
            autoLoginPanel.setVisibility(View.VISIBLE);
            statusView.setText(R.string.saved_credentials_found);
        } else {
            // No stored credentials -> send the user straight to manual login.
            goToLogin();
        }
    }

    private void startAutoSignIn() {
        if (!BiometricAuthHelper.canAuthenticate(this)) {
            statusView.setText(R.string.biometric_unavailable);
            return;
        }
        try {
            byte[] iv = credentialStore.getStoredIv();
            if (iv == null) {
                goToLogin();
                return;
            }
            Cipher cipher = cryptoManager.getDecryptCipher(iv);
            biometricAuthHelper.authenticate(
                    getString(R.string.biometric_signin_title),
                    getString(R.string.biometric_signin_subtitle),
                    cipher,
                    new BiometricAuthHelper.Callback() {
                        @Override
                        public void onSuccess(@NonNull Cipher unlocked) {
                            decryptAndProceed(unlocked);
                        }

                        @Override
                        public void onError(@NonNull String message) {
                            runOnUiThread(() -> statusView.setText(
                                    getString(R.string.auth_failed)));
                        }

                        @Override
                        public void onCancelled() {
                            // No-op: user chose to dismiss the prompt.
                        }
                    });
        } catch (Exception e) {
            SecureLog.e("Auto sign-in setup failed", e);
            // Key likely invalidated: reset and fall back to manual login.
            credentialStore.clear();
            goToLogin();
        }
    }

    private void decryptAndProceed(Cipher unlockedCipher) {
        try {
            Credentials credentials = credentialStore.load(unlockedCipher);
            if (credentials == null) {
                runOnUiThread(this::goToLogin);
                return;
            }
            // Credentials would normally authenticate against a backend here.
            // This local-only sample simply forwards the username onward and
            // immediately wipes the password from memory.
            String username = credentials.getUsername();
            credentials.wipe();
            runOnUiThread(() -> goToHome(username));
        } catch (Exception e) {
            SecureLog.e("Credential decryption failed", e);
            runOnUiThread(() -> statusView.setText(getString(R.string.auth_failed)));
        }
    }

    private void goToLogin() {
        startActivity(new Intent(this, LoginActivity.class));
    }

    private void goToHome(String username) {
        Intent intent = new Intent(this, HomeActivity.class);
        intent.putExtra(HomeActivity.EXTRA_USERNAME, username);
        startActivity(intent);
        finish();
    }
}
