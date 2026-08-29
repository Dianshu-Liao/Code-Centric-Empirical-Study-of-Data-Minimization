package com.example.tokenclient;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import com.example.tokenclient.crypto.KeystoreManager;
import com.example.tokenclient.data.TokenStore;
import com.example.tokenclient.network.ApiClient;
import com.example.tokenclient.util.SecureLog;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.crypto.Cipher;

/**
 * Entry point wiring together the secure token workflow.
 *
 * Data-minimization guidelines applied:
 *  - No permissions or biometric prompts are requested at launch. Every biometric
 *    request is triggered exclusively by a user-initiated button tap (save / call).
 *  - The plaintext token exists only transiently in memory during a user action.
 *  - The token is given a short TTL (task-scoped credential) when saved.
 *  - Logout clears the local store AND deletes the AndroidKeyStore key.
 *  - Any in-flight biometric session is cancelled in onPause() to avoid stale state.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    // Short-lived, task-scoped credential lifetime (1 hour).
    private static final long TOKEN_TTL_MS = 60L * 60L * 1000L;

    private EditText tokenInput;
    private TextView statusView;

    private TokenStore tokenStore;
    private KeystoreManager keystoreManager;

    private BiometricPrompt activePrompt;
    private final ExecutorService networkExecutor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tokenInput = findViewById(R.id.token_input);
        statusView = findViewById(R.id.status_view);
        Button saveButton = findViewById(R.id.save_button);
        Button callButton = findViewById(R.id.call_button);
        Button logoutButton = findViewById(R.id.logout_button);

        tokenStore = new TokenStore(this);
        keystoreManager = new KeystoreManager();

        // Permission-relevant work is bound to explicit, user-initiated callbacks.
        saveButton.setOnClickListener(v -> onSaveClicked());
        callButton.setOnClickListener(v -> onCallClicked());
        logoutButton.setOnClickListener(v -> onLogoutClicked());
    }

    private void onSaveClicked() {
        final String token = tokenInput.getText().toString();
        if (TextUtils.isEmpty(token)) {
            statusView.setText(R.string.status_empty);
            return;
        }
        if (!canAuthenticate()) {
            return;
        }
        try {
            Cipher encryptCipher = keystoreManager.getEncryptCipher();
            BiometricPrompt.PromptInfo info = buildPrompt(getString(R.string.biometric_save_title));
            activePrompt = new BiometricPrompt(this,
                    ContextCompat.getMainExecutor(this),
                    new BiometricPrompt.AuthenticationCallback() {
                        @Override
                        public void onAuthenticationSucceeded(
                                @NonNull BiometricPrompt.AuthenticationResult result) {
                            encryptAndStore(token, result.getCryptoObject());
                        }
                    });
            activePrompt.authenticate(info, new BiometricPrompt.CryptoObject(encryptCipher));
        } catch (Exception e) {
            SecureLog.e(TAG, "Save init failed", e);
            statusView.setText(R.string.status_none);
        }
    }

    private void encryptAndStore(String token, BiometricPrompt.CryptoObject cryptoObject) {
        try {
            Cipher cipher = cryptoObject.getCipher();
            byte[] ciphertext = cipher.doFinal(token.getBytes(StandardCharsets.UTF_8));
            tokenStore.save(cipher.getIV(), ciphertext, TOKEN_TTL_MS);
            tokenInput.setText(""); // Do not keep plaintext on screen.
            statusView.setText(R.string.status_saved);
        } catch (Exception e) {
            SecureLog.e(TAG, "Encrypt/store failed", e);
            statusView.setText(R.string.status_none);
        }
    }

    private void onCallClicked() {
        byte[] iv = tokenStore.getIv();
        byte[] ciphertext = tokenStore.getCiphertext(); // wipes if expired
        if (iv == null || ciphertext == null) {
            statusView.setText(R.string.status_none);
            return;
        }
        if (!canAuthenticate()) {
            return;
        }
        try {
            Cipher decryptCipher = keystoreManager.getDecryptCipher(iv);
            BiometricPrompt.PromptInfo info = buildPrompt(getString(R.string.biometric_call_title));
            activePrompt = new BiometricPrompt(this,
                    ContextCompat.getMainExecutor(this),
                    new BiometricPrompt.AuthenticationCallback() {
                        @Override
                        public void onAuthenticationSucceeded(
                                @NonNull BiometricPrompt.AuthenticationResult result) {
                            decryptAndCall(ciphertext, result.getCryptoObject());
                        }
                    });
            activePrompt.authenticate(info, new BiometricPrompt.CryptoObject(decryptCipher));
        } catch (Exception e) {
            SecureLog.e(TAG, "Call init failed", e);
            statusView.setText(R.string.status_none);
        }
    }

    private void decryptAndCall(byte[] ciphertext, BiometricPrompt.CryptoObject cryptoObject) {
        statusView.setText(R.string.status_calling);
        final String endpoint = getString(R.string.api_endpoint);
        networkExecutor.execute(() -> {
            String token = null;
            try {
                Cipher cipher = cryptoObject.getCipher();
                byte[] plain = cipher.doFinal(ciphertext);
                token = new String(plain, StandardCharsets.UTF_8);
                final String result = ApiClient.get(endpoint, token);
                runOnUiThread(() -> statusView.setText(result));
            } catch (Exception e) {
                SecureLog.e(TAG, "Decrypt/call failed", e);
                runOnUiThread(() -> statusView.setText(R.string.status_none));
            } finally {
                // Best-effort scrubbing of the transient plaintext reference.
                token = null;
            }
        });
    }

    private void onLogoutClicked() {
        // Trigger credential + session cleanup on logout / credential reset.
        tokenStore.clear();
        keystoreManager.deleteKey();
        tokenInput.setText("");
        statusView.setText(R.string.status_cleared);
    }

    private boolean canAuthenticate() {
        int result = BiometricManager.from(this)
                .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG);
        if (result != BiometricManager.BIOMETRIC_SUCCESS) {
            statusView.setText("Strong biometrics not available on this device.");
            return false;
        }
        return true;
    }

    private BiometricPrompt.PromptInfo buildPrompt(String title) {
        return new BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(getString(R.string.biometric_subtitle))
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .setNegativeButtonText(getString(R.string.biometric_cancel))
                .build();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel any in-flight biometric session to avoid stale authentication state.
        if (activePrompt != null) {
            activePrompt.cancelAuthentication();
            activePrompt = null;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        networkExecutor.shutdownNow();
    }
}
