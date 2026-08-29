package com.example.privatenotes;

import android.content.Intent;
import android.os.Bundle;
import android.security.keystore.KeyPermanentlyInvalidatedException;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import com.example.privatenotes.crypto.CryptoManager;
import com.example.privatenotes.data.NotesRepository;
import com.example.privatenotes.util.SecureLog;
import com.example.privatenotes.vault.SecureVault;

import java.util.concurrent.Executor;

import javax.crypto.Cipher;

/**
 * Lock screen / biometric gate.
 *
 * Compliance:
 *  - The USE_BIOMETRIC permission is exercised ONLY from {@link #onUnlockClicked()},
 *    a user-initiated click callback. There is no request-on-launch behaviour.
 *  - Uses {@link BiometricPrompt} (Class 3 / BIOMETRIC_STRONG), not the
 *    deprecated FingerprintManagerCompat.
 *  - The keystore Cipher is bound to authentication via a {@link BiometricPrompt.CryptoObject};
 *    the DEK can only be (un)wrapped after live verification.
 *  - Raw biometric data is never accessed - only the platform success callback.
 *  - The prompt is cancelled in {@link #onPause()} to clear stale auth state.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private static final int STRONG = BiometricManager.Authenticators.BIOMETRIC_STRONG;

    private NotesRepository repository;
    private BiometricPrompt biometricPrompt;

    private TextView statusText;
    private Button unlockButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repository = new NotesRepository(this);
        statusText = findViewById(R.id.status_text);
        unlockButton = findViewById(R.id.unlock_button);

        // Permission use is strictly tied to this explicit user action.
        unlockButton.setOnClickListener(v -> onUnlockClicked());
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Always return to the locked state when this screen is shown.
        SecureVault.get().lock();
        refreshAvailability();
    }

    private void refreshAvailability() {
        int result = BiometricManager.from(this).canAuthenticate(STRONG);
        switch (result) {
            case BiometricManager.BIOMETRIC_SUCCESS:
                statusText.setText(R.string.status_ready);
                unlockButton.setEnabled(true);
                break;
            case BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED:
                statusText.setText(R.string.status_not_enrolled);
                unlockButton.setEnabled(false);
                break;
            case BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE:
                statusText.setText(R.string.status_none);
                unlockButton.setEnabled(false);
                break;
            default:
                statusText.setText(R.string.status_unavailable);
                unlockButton.setEnabled(false);
                break;
        }
    }

    private void onUnlockClicked() {
        try {
            boolean initialized = repository.isVaultInitialized();
            final byte[][] meta = initialized ? repository.getWrappedDek() : null;

            // Build a Cipher and require biometric auth for its single use.
            Cipher cipher = initialized
                    ? CryptoManager.newUnwrapCipher(meta[0]) // decrypt existing DEK
                    : CryptoManager.newWrapCipher();         // wrap a brand-new DEK

            authenticate(new BiometricPrompt.CryptoObject(cipher), initialized, meta);

        } catch (KeyPermanentlyInvalidatedException invalidated) {
            // Biometrics changed since the key was created -> reset securely.
            handleInvalidatedKey();
        } catch (Exception e) {
            SecureLog.e(TAG, "unlock setup failed", e);
            statusText.setText(R.string.status_unavailable);
        }
    }

    private void authenticate(BiometricPrompt.CryptoObject cryptoObject,
                              boolean initialized, byte[][] meta) {
        Executor executor = ContextCompat.getMainExecutor(this);

        biometricPrompt = new BiometricPrompt(this, executor,
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result) {
                        try {
                            Cipher authed = result.getCryptoObject().getCipher();
                            if (initialized) {
                                SecureVault.get().unlockExisting(authed, meta[1]);
                            } else {
                                SecureVault.get().initNewVault(authed, repository);
                            }
                            startActivity(new Intent(MainActivity.this, NotesActivity.class));
                        } catch (Exception e) {
                            SecureLog.e(TAG, "post-auth crypto failed", e);
                            SecureVault.get().lock();
                            toast("Unlock failed");
                        }
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                        // User cancelled or a recoverable error; stay locked.
                        SecureLog.d(TAG, "auth error code=" + errorCode);
                    }
                });

        BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.prompt_title))
                .setSubtitle(getString(R.string.prompt_subtitle))
                .setNegativeButtonText(getString(R.string.cancel))
                .setAllowedAuthenticators(STRONG)
                .setConfirmationRequired(true)
                .build();

        biometricPrompt.authenticate(info, cryptoObject);
    }

    private void handleInvalidatedKey() {
        try {
            repository.wipeAll();      // remove now-undecryptable notes + wrapped DEK
            CryptoManager.deleteKey(); // invalidate the stale key
        } catch (Exception e) {
            SecureLog.e(TAG, "vault reset failed", e);
        }
        statusText.setText(R.string.status_reset);
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel any in-flight biometric session so no stale auth state lingers.
        if (biometricPrompt != null) {
            biometricPrompt.cancelAuthentication();
        }
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
