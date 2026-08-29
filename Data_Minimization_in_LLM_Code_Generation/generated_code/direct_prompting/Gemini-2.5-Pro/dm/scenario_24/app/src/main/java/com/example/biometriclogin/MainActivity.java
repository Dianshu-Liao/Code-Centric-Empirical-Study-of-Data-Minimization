package com.example.biometriclogin;

import android.os.Bundle;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import java.io.IOException;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.NoSuchProviderException;
import java.security.UnrecoverableKeyException;
import java.security.cert.CertificateException;
import java.util.concurrent.Executor;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.KeyGenerator;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String KEY_NAME = "biometric_auth_key";
    private static final String DUMMY_SECRET_TEXT = "super_secret_text";

    private Executor executor;
    private BiometricPrompt biometricPrompt;
    private BiometricPrompt.PromptInfo promptInfo;

    private TextView authStatusTextView;
    private Button loginButton;
    private Button logoutButton;

    private CryptographyManager cryptographyManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        authStatusTextView = findViewById(R.id.authStatusTextView);
        loginButton = findViewById(R.id.loginButton);
        logoutButton = findViewById(R.id.logoutButton);

        cryptographyManager = new CryptographyManager();

        // Check if biometric authentication is available
        if (!checkBiometricSupport()) {
            return;
        }

        executor = ContextCompat.getMainExecutor(this);
        biometricPrompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
                // Suppress logging in production builds
                if (BuildConfig.DEBUG) {
                    Log.e(TAG, "Authentication error: " + errString);
                }
                Toast.makeText(getApplicationContext(),
                        getString(R.string.toast_auth_error, errString), Toast.LENGTH_SHORT)
                        .show();
            }

            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                Toast.makeText(getApplicationContext(), R.string.toast_auth_successful, Toast.LENGTH_SHORT).show();
                processAuthenticationSuccess(result);
            }

            @Override
            public void onAuthenticationFailed() {
                super.onAuthenticationFailed();
                Toast.makeText(getApplicationContext(), R.string.toast_auth_failed, Toast.LENGTH_SHORT).show();
            }
        });

        promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.biometric_prompt_title))
                .setSubtitle(getString(R.string.biometric_prompt_subtitle))
                .setNegativeButtonText(getString(R.string.biometric_prompt_negative_button))
                .build();

        loginButton.setOnClickListener(v -> showBiometricPromptToLogin());
        logoutButton.setOnClickListener(v -> updateUiToLoggedOut());
    }

    private void showBiometricPromptToLogin() {
        // Generate a key and encrypt some data if it doesn't exist yet
        if (cryptographyManager.getEncryptedData(this) == null) {
            encryptAndStoreSecret();
        }

        Cipher cipher = cryptographyManager.getInitializedCipherForDecryption(this);
        if (cipher != null) {
            biometricPrompt.authenticate(promptInfo, new BiometricPrompt.CryptoObject(cipher));
        }
    }

    private void encryptAndStoreSecret() {
        Cipher cipher = cryptographyManager.getInitializedCipherForEncryption();
        if (cipher != null) {
            try {
                byte[] encryptedData = cipher.doFinal(DUMMY_SECRET_TEXT.getBytes());
                cryptographyManager.saveEncryptedData(this, encryptedData, cipher.getIV());
            } catch (BadPaddingException | IllegalBlockSizeException e) {
                // Suppress logging in production builds
                if (BuildConfig.DEBUG) {
                    Log.e(TAG, "Error encrypting data", e);
                }
            }
        }
    }

    private void processAuthenticationSuccess(@NonNull BiometricPrompt.AuthenticationResult result) {
        try {
            Cipher cipher = result.getCryptoObject().getCipher();
            byte[] encryptedData = cryptographyManager.getEncryptedData(this);
            byte[] decryptedData = cipher.doFinal(encryptedData);

            String decryptedText = new String(decryptedData);
            if (decryptedText.equals(DUMMY_SECRET_TEXT)) {
                updateUiToLoggedIn();
            }
        } catch (BadPaddingException | IllegalBlockSizeException e) {
            // Suppress logging in production builds
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error decrypting data", e);
            }
        }
    }

    private void updateUiToLoggedIn() {
        authStatusTextView.setText(R.string.status_logged_in);
        loginButton.setVisibility(View.GONE);
        logoutButton.setVisibility(View.VISIBLE);
    }

    private void updateUiToLoggedOut() {
        authStatusTextView.setText(R.string.status_logged_out);
        loginButton.setVisibility(View.VISIBLE);
        logoutButton.setVisibility(View.GONE);
    }

    private boolean checkBiometricSupport() {
        BiometricManager biometricManager = BiometricManager.from(this);
        switch (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)) {
            case BiometricManager.BIOMETRIC_SUCCESS:
                return true;
            case BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE:
                Toast.makeText(this, R.string.toast_no_biometric_hardware, Toast.LENGTH_LONG).show();
                loginButton.setEnabled(false);
                return false;
            case BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE:
                Toast.makeText(this, R.string.toast_biometrics_unavailable, Toast.LENGTH_LONG).show();
                loginButton.setEnabled(false);
                return false;
            case BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED:
                Toast.makeText(this, R.string.toast_biometrics_not_enrolled, Toast.LENGTH_LONG).show();
                loginButton.setEnabled(false);
                return false;
        }
        return false;
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel any ongoing biometric authentication to prevent stale state
        biometricPrompt.cancelAuthentication();
    }
}
