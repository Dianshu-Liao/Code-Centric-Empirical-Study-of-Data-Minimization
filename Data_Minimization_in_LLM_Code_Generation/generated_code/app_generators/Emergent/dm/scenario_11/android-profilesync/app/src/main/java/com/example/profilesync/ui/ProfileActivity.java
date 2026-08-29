package com.example.profilesync.ui;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.profilesync.R;
import com.example.profilesync.data.ProfileRepository;
import com.example.profilesync.data.model.EncryptedRecord;
import com.example.profilesync.data.model.Profile;
import com.example.profilesync.network.ApiClient;
import com.example.profilesync.network.TokenProvider;
import com.example.profilesync.network.dto.ProfileSyncRequest;
import com.example.profilesync.network.dto.ProfileSyncResponse;
import com.example.profilesync.security.BiometricAuthenticator;
import com.example.profilesync.security.CryptoManager;
import com.example.profilesync.util.SecureLog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import org.json.JSONException;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import javax.crypto.Cipher;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Profile form screen. Each sensitive action is user-initiated and, where it touches the
 * encryption key, is gated behind a live BiometricPrompt (CryptoObject) session.
 *
 *  - "Unlock & load"  -> decrypt local record (biometric-gated)
 *  - "Save"           -> encrypt + persist locally with TTL (biometric-gated)
 *  - "Sync to cloud"  -> transmit ONLY the profile fields with a short-lived token
 *  - "Log out & wipe" -> delete local rows + destroy the AndroidKeyStore key + drop token
 */
public class ProfileActivity extends AppCompatActivity {

    private static final String TAG = "ProfileActivity";
    private static final long LOCAL_TTL_MILLIS = TimeUnit.DAYS.toMillis(30);

    private final CryptoManager cryptoManager = new CryptoManager();
    private final BiometricAuthenticator biometric = new BiometricAuthenticator();
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final TokenProvider tokenProvider = new TokenProvider();

    private ProfileRepository repository;

    private TextInputEditText inputDisplayName;
    private TextInputEditText inputEmail;
    private TextInputEditText inputPhone;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        repository = new ProfileRepository(this);

        inputDisplayName = findViewById(R.id.inputDisplayName);
        inputEmail = findViewById(R.id.inputEmail);
        inputPhone = findViewById(R.id.inputPhone);

        MaterialButton btnUnlockLoad = findViewById(R.id.btnUnlockLoad);
        MaterialButton btnSave = findViewById(R.id.btnSave);
        MaterialButton btnSync = findViewById(R.id.btnSync);
        MaterialButton btnLogout = findViewById(R.id.btnLogout);

        btnUnlockLoad.setOnClickListener(v -> onUnlockAndLoad());
        btnSave.setOnClickListener(v -> onSave());
        btnSync.setOnClickListener(v -> onSync());
        btnLogout.setOnClickListener(v -> onLogout());

        // Enforce the time-based retention policy on entry (still a user-initiated screen open).
        io.execute(() -> repository.purgeExpired());
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel any stale biometric session so it cannot resolve while backgrounded.
        biometric.cancel();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        io.shutdown();
    }

    // ---------------------------------------------------------------------------------------------
    // Load (decrypt)
    // ---------------------------------------------------------------------------------------------

    private void onUnlockAndLoad() {
        if (!ensureBiometricAvailable()) {
            return;
        }
        io.execute(() -> {
            final EncryptedRecord record = repository.readEncrypted();
            runOnUiThread(() -> {
                if (record == null) {
                    toast(R.string.msg_no_local);
                    return;
                }
                if (record.isExpired(System.currentTimeMillis())) {
                    io.execute(() -> repository.purgeExpired());
                    toast(R.string.msg_expired);
                    return;
                }
                try {
                    cryptoManager.ensureKey();
                    Cipher decryptCipher = cryptoManager.newDecryptCipher(record.iv);
                    biometric.authenticate(
                            this, decryptCipher,
                            getString(R.string.bio_title),
                            getString(R.string.bio_subtitle),
                            getString(R.string.bio_negative),
                            new BiometricAuthenticator.Callback() {
                                @Override
                                public void onSuccess(@NonNull Cipher cipher) {
                                    decryptAndFill(cipher, record.payload);
                                }

                                @Override
                                public void onFailure(@NonNull CharSequence reason) {
                                    SecureLog.w(TAG, "Unlock cancelled/failed");
                                    toast(reason.toString());
                                }
                            });
                } catch (Exception e) {
                    SecureLog.e(TAG, "Decrypt setup failed", e);
                    toast(getString(R.string.msg_bio_unavailable));
                }
            });
        });
    }

    private void decryptAndFill(Cipher cipher, byte[] payload) {
        io.execute(() -> {
            try {
                byte[] plaintext = cipher.doFinal(payload);
                Profile profile = Profile.fromBytes(plaintext);
                java.util.Arrays.fill(plaintext, (byte) 0);
                runOnUiThread(() -> {
                    inputDisplayName.setText(profile.displayName);
                    inputEmail.setText(profile.email);
                    inputPhone.setText(profile.phone);
                    toast(R.string.msg_loaded);
                });
            } catch (JSONException | javax.crypto.IllegalBlockSizeException
                    | javax.crypto.BadPaddingException e) {
                SecureLog.e(TAG, "Decrypt failed", e);
                runOnUiThread(() -> toast(getString(R.string.msg_bio_unavailable)));
            }
        });
    }

    // ---------------------------------------------------------------------------------------------
    // Save (encrypt)
    // ---------------------------------------------------------------------------------------------

    private void onSave() {
        final Profile profile = readForm();
        if (!profile.isValid()) {
            toast(R.string.msg_invalid_input);
            return;
        }
        if (!ensureBiometricAvailable()) {
            return;
        }
        try {
            cryptoManager.ensureKey();
            Cipher encryptCipher = cryptoManager.newEncryptCipher();
            biometric.authenticate(
                    this, encryptCipher,
                    getString(R.string.bio_title),
                    getString(R.string.bio_subtitle),
                    getString(R.string.bio_negative),
                    new BiometricAuthenticator.Callback() {
                        @Override
                        public void onSuccess(@NonNull Cipher cipher) {
                            encryptAndStore(cipher, profile);
                        }

                        @Override
                        public void onFailure(@NonNull CharSequence reason) {
                            SecureLog.w(TAG, "Save cancelled/failed");
                            toast(reason.toString());
                        }
                    });
        } catch (Exception e) {
            SecureLog.e(TAG, "Encrypt setup failed", e);
            toast(getString(R.string.msg_bio_unavailable));
        }
    }

    private void encryptAndStore(Cipher cipher, Profile profile) {
        io.execute(() -> {
            try {
                byte[] plaintext = profile.toBytes();
                byte[] ciphertext = cipher.doFinal(plaintext);
                byte[] iv = cipher.getIV();
                java.util.Arrays.fill(plaintext, (byte) 0);
                repository.saveEncrypted(iv, ciphertext, LOCAL_TTL_MILLIS);
                runOnUiThread(() -> toast(R.string.msg_saved));
            } catch (javax.crypto.IllegalBlockSizeException
                    | javax.crypto.BadPaddingException e) {
                SecureLog.e(TAG, "Encrypt failed", e);
                runOnUiThread(() -> toast(getString(R.string.msg_bio_unavailable)));
            }
        });
    }

    // ---------------------------------------------------------------------------------------------
    // Sync (network)
    // ---------------------------------------------------------------------------------------------

    private void onSync() {
        final Profile profile = readForm();
        if (!profile.isValid()) {
            toast(R.string.msg_invalid_input);
            return;
        }

        // Transmit ONLY the required fields; identity is carried by the short-lived token.
        ProfileSyncRequest body =
                new ProfileSyncRequest(profile.displayName, profile.email, profile.phone);

        ApiClient.get()
                .syncProfile(tokenProvider.bearerHeader(), body)
                .enqueue(new Callback<ProfileSyncResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<ProfileSyncResponse> call,
                                           @NonNull Response<ProfileSyncResponse> response) {
                        if (response.isSuccessful()) {
                            io.execute(() -> repository.markSynced());
                            toast(R.string.msg_synced);
                        } else {
                            SecureLog.w(TAG, "Sync HTTP status " + response.code());
                            toast(R.string.msg_sync_failed);
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<ProfileSyncResponse> call,
                                          @NonNull Throwable t) {
                        SecureLog.e(TAG, "Sync failed", t);
                        toast(R.string.msg_sync_failed);
                    }
                });
    }

    // ---------------------------------------------------------------------------------------------
    // Logout / wipe
    // ---------------------------------------------------------------------------------------------

    private void onLogout() {
        io.execute(() -> {
            repository.wipeAll();
            tokenProvider.invalidate();
            try {
                cryptoManager.deleteKey();
            } catch (Exception e) {
                SecureLog.e(TAG, "Key deletion failed", e);
            }
            runOnUiThread(() -> {
                inputDisplayName.setText("");
                inputEmail.setText("");
                inputPhone.setText("");
                toast(R.string.msg_wiped);
            });
        });
    }

    // ---------------------------------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------------------------------

    private Profile readForm() {
        return new Profile(
                textOf(inputDisplayName),
                textOf(inputEmail),
                textOf(inputPhone));
    }

    private String textOf(TextInputEditText field) {
        CharSequence cs = field.getText();
        return TextUtils.isEmpty(cs) ? "" : cs.toString();
    }

    private boolean ensureBiometricAvailable() {
        if (!biometric.canAuthenticate(this)) {
            toast(R.string.msg_bio_unavailable);
            return false;
        }
        return true;
    }

    private void toast(int resId) {
        Toast.makeText(this, resId, Toast.LENGTH_SHORT).show();
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
