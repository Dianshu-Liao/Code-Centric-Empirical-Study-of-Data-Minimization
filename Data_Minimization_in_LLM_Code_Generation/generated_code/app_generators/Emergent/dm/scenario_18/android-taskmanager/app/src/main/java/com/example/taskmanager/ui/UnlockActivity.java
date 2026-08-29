package com.example.taskmanager.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.taskmanager.R;
import com.example.taskmanager.security.BiometricAuthManager;
import com.example.taskmanager.security.CryptoManager;
import com.example.taskmanager.security.SecretVault;
import com.example.taskmanager.util.RetentionPolicy;
import com.example.taskmanager.util.SecureLog;
import com.google.android.material.button.MaterialButton;

import javax.crypto.Cipher;

/**
 * Launcher screen enforcing biometric app-lock.
 *
 * The biometric prompt is triggered exclusively by the user tapping "Unlock"
 * (never automatically in a lifecycle callback), and it is cancelled in
 * {@link #onPause()} to avoid stale authentication state.
 */
public class UnlockActivity extends AppCompatActivity {

    private static final String TAG = "UnlockActivity";

    private BiometricAuthManager biometrics;
    private TextView statusView;
    private MaterialButton unlockButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_unlock);

        biometrics = new BiometricAuthManager(this);
        statusView = findViewById(R.id.unlock_status);
        unlockButton = findViewById(R.id.unlock_button);

        unlockButton.setOnClickListener(this::onUnlockClicked);
    }

    private void onUnlockClicked(View v) {
        if (!BiometricAuthManager.canAuthenticate(this)) {
            if (BiometricAuthManager.noneEnrolled(this)) {
                statusView.setText(R.string.unlock_no_biometric_enrolled);
            } else {
                statusView.setText(R.string.unlock_biometric_unavailable);
            }
            return;
        }

        try {
            if (!CryptoManager.hasKey() || !SecretVault.exists(this)) {
                startFirstTimeSetup();
            } else {
                startUnlock();
            }
        } catch (Exception e) {
            SecureLog.e(TAG, "Key state check failed", e);
            statusView.setText(R.string.unlock_error_generic);
        }
    }

    private void startFirstTimeSetup() throws Exception {
        // Provision a fresh master key + wrapped DEK. Wrapping requires the user
        // to authenticate the encrypt cipher via BiometricPrompt (CryptoObject).
        SecretVault.wipe(this);
        CryptoManager.deleteKey();
        CryptoManager.createKey();

        Cipher encryptCipher = CryptoManager.getEncryptCipher();
        biometrics.authenticate(
                getString(R.string.unlock_setup_title),
                getString(R.string.unlock_setup_subtitle),
                encryptCipher,
                new BiometricAuthManager.Callback() {
                    @Override
                    public void onAuthenticated(@NonNull Cipher authorizedCipher) {
                        try {
                            SecretVault.setup(UnlockActivity.this, authorizedCipher);
                            proceed();
                        } catch (Exception e) {
                            SecureLog.e(TAG, "Vault setup failed", e);
                            statusView.setText(R.string.unlock_error_generic);
                        }
                    }

                    @Override
                    public void onError(@NonNull CharSequence message, boolean permanent) {
                        statusView.setText(message);
                    }
                });
    }

    private void startUnlock() throws Exception {
        Cipher decryptCipher;
        try {
            decryptCipher = SecretVault.buildUnlockCipher(this);
        } catch (Exception keyInvalid) {
            // Key invalidated (e.g. new biometric enrolled): re-provision.
            SecureLog.d(TAG, "Master key invalidated; re-provisioning");
            startFirstTimeSetup();
            return;
        }

        biometrics.authenticate(
                getString(R.string.unlock_title),
                getString(R.string.unlock_subtitle),
                decryptCipher,
                new BiometricAuthManager.Callback() {
                    @Override
                    public void onAuthenticated(@NonNull Cipher authorizedCipher) {
                        try {
                            SecretVault.unlock(UnlockActivity.this, authorizedCipher);
                            proceed();
                        } catch (Exception e) {
                            SecureLog.e(TAG, "Unlock failed", e);
                            statusView.setText(R.string.unlock_error_generic);
                        }
                    }

                    @Override
                    public void onError(@NonNull CharSequence message, boolean permanent) {
                        statusView.setText(message);
                    }
                });
    }

    private void proceed() {
        // Enforce time-based expiry immediately after a successful unlock.
        RetentionPolicy.enforce(this);
        startActivity(new Intent(this, TaskListActivity.class));
        finish();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel any in-flight biometric session to avoid stale auth state.
        biometrics.cancel();
    }
}
