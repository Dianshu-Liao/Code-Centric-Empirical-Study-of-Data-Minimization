package com.example.encryptednotes;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentActivity;

import com.example.encryptednotes.auth.BiometricAuthenticator;
import com.example.encryptednotes.crypto.CryptoManager;
import com.example.encryptednotes.crypto.KeyStoreManager;
import com.example.encryptednotes.data.NoteRepository;
import com.example.encryptednotes.util.SecureLog;

import javax.crypto.Cipher;

/**
 * Launcher / lock screen.
 *
 * IMPORTANT (data minimization): the biometric request is NEVER issued
 * automatically in onCreate/onResume. It is only triggered by an explicit
 * user tap on the unlock button — there is no request-all-on-launch behaviour
 * and no permission is requested in a launcher/lifecycle context.
 */
public class MainActivity extends FragmentActivity {

    private static final String TAG = "MainActivity";

    private BiometricAuthenticator authenticator;
    private NoteRepository repository;
    private TextView statusView;
    private Button unlockButton;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repository = new NoteRepository(this);
        authenticator = new BiometricAuthenticator(this);

        statusView = findViewById(R.id.status_text);
        unlockButton = findViewById(R.id.unlock_button);

        // User-initiated: the permission-backed biometric flow starts here only.
        unlockButton.setOnClickListener(v -> onUnlockClicked());
    }

    private void onUnlockClicked() {
        if (!BiometricAuthenticator.canAuthenticate(this)) {
            statusView.setText(R.string.biometric_unavailable);
            return;
        }

        final Cipher unlockCipher;
        try {
            // Building the encrypt cipher may surface an invalidated key.
            unlockCipher = CryptoManager.newEncryptCipher();
        } catch (Exception e) {
            if (CryptoManager.isKeyInvalidated(e)) {
                handleInvalidatedKey();
            } else {
                SecureLog.e(TAG, "Unable to prepare cipher");
                statusView.setText(R.string.unlock_error);
            }
            return;
        }

        authenticator.authenticate(unlockCipher, new BiometricAuthenticator.Callback() {
            @Override
            public void onSuccess() {
                SecureLog.d(TAG, "Unlock succeeded");
                startActivity(new Intent(MainActivity.this, NoteListActivity.class));
            }

            @Override
            public void onFailure(CharSequence reason, boolean permanent) {
                statusView.setText(reason);
            }
        });
    }

    /**
     * If biometric enrollment changed the key is permanently invalidated and
     * all prior ciphertext is unreadable. We wipe stale sensitive state and
     * recreate a fresh key so the user can start over securely.
     */
    private void handleInvalidatedKey() {
        try {
            repository.wipeAll();               // removes old rows + key
            KeyStoreManager.getOrCreateKey();   // regenerate a fresh key
            statusView.setText(R.string.key_reset);
        } catch (Exception e) {
            SecureLog.e(TAG, "Key reset failed");
            statusView.setText(R.string.unlock_error);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel any in-flight biometric session to avoid stale auth state.
        authenticator.cancel();
    }
}
