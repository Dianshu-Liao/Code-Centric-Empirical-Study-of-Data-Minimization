package com.example.scenario21;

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

import com.example.scenario21.auth.AuthService;
import com.example.scenario21.data.SessionRecord;
import com.example.scenario21.data.SessionRepository;
import com.example.scenario21.security.SecureCryptoManager;
import com.example.scenario21.util.SafeLog;

import java.security.GeneralSecurityException;
import java.text.DateFormat;
import java.util.Date;
import java.util.concurrent.Executor;

import javax.crypto.Cipher;

public final class MainActivity extends AppCompatActivity {
    private static final String TAG = "MainActivity";

    private EditText usernameInput;
    private EditText passwordInput;
    private TextView statusText;

    private SessionRepository repository;
    private AuthService authService;
    private SecureCryptoManager cryptoManager;
    private Executor executor;
    private BiometricPrompt activePrompt;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repository = new SessionRepository(this);
        authService = new AuthService();
        cryptoManager = new SecureCryptoManager();
        executor = ContextCompat.getMainExecutor(this);

        usernameInput = findViewById(R.id.username_input);
        passwordInput = findViewById(R.id.password_input);
        statusText = findViewById(R.id.status_text);
        Button loginButton = findViewById(R.id.login_button);
        Button logoutButton = findViewById(R.id.logout_button);
        Button refreshButton = findViewById(R.id.refresh_button);

        loginButton.setOnClickListener(v -> startLoginFlow());
        logoutButton.setOnClickListener(v -> {
            repository.logout();
            renderSessionState();
        });
        refreshButton.setOnClickListener(v -> renderSessionState());

        renderSessionState();
    }

    @Override
    protected void onPause() {
        super.onPause();
        cancelBiometricPrompt();
    }

    private void startLoginFlow() {
        String username = usernameInput.getText() == null ? "" : usernameInput.getText().toString();
        String password = passwordInput.getText() == null ? "" : passwordInput.getText().toString();
        if (TextUtils.isEmpty(username) || TextUtils.isEmpty(password)) {
            statusText.setText(R.string.error_missing_credentials);
            return;
        }
        if (!isBiometricAvailable()) {
            statusText.setText(R.string.error_biometric_unavailable);
            return;
        }

        Cipher encryptionCipher;
        try {
            encryptionCipher = cryptoManager.createBiometricBoundEncryptionCipher();
        } catch (GeneralSecurityException e) {
            SafeLog.e(TAG, "Failed to create biometric encryption cipher", e);
            statusText.setText(R.string.error_crypto_failed);
            return;
        }

        BiometricPrompt prompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                statusText.setText(getString(R.string.auth_failed_template, errString));
            }

            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                try {
                    BiometricPrompt.CryptoObject cryptoObject = result.getCryptoObject();
                    Cipher authenticatedCipher = cryptoObject != null ? cryptoObject.getCipher() : null;
                    if (authenticatedCipher == null) {
                        statusText.setText(R.string.error_crypto_failed);
                        return;
                    }
                    SessionRecord record = authService.login(username, password);
                    repository.saveSession(record, authenticatedCipher);
                    passwordInput.setText("");
                    renderSessionState();
                } catch (IllegalArgumentException e) {
                    statusText.setText(R.string.error_invalid_credentials);
                } catch (GeneralSecurityException e) {
                    SafeLog.e(TAG, "Failed to save encrypted session", e);
                    statusText.setText(R.string.error_crypto_failed);
                }
            }

            @Override
            public void onAuthenticationFailed() {
                statusText.setText(R.string.error_auth_retry);
            }
        });

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.biometric_title))
                .setSubtitle(getString(R.string.biometric_subtitle))
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG
                        | BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                .build();

        activePrompt = prompt;
        prompt.authenticate(promptInfo, new BiometricPrompt.CryptoObject(encryptionCipher));
    }

    private boolean isBiometricAvailable() {
        BiometricManager biometricManager = BiometricManager.from(this);
        int status = biometricManager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG
                        | BiometricManager.Authenticators.DEVICE_CREDENTIAL
        );
        return status == BiometricManager.BIOMETRIC_SUCCESS;
    }

    private void renderSessionState() {
        SessionRecord session = repository.getActiveSession();
        if (session == null) {
            statusText.setText(R.string.status_no_session);
            return;
        }

        String readableExpiry = DateFormat.getDateTimeInstance().format(new Date(session.getExpiresAt()));
        String status = getString(
                R.string.status_active_session_template,
                session.getUsername(),
                readableExpiry
        );
        statusText.setText(status);
    }

    private void cancelBiometricPrompt() {
        if (activePrompt != null) {
            activePrompt.cancelAuthentication();
        }
        activePrompt = null;
    }
}
