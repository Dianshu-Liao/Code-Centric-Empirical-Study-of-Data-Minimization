package com.example.secureprofile;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.secureprofile.auth.BiometricAuthManager;
import com.example.secureprofile.crypto.CryptoManager;
import com.example.secureprofile.crypto.KeystoreManager;
import com.example.secureprofile.data.ProfileRepository;
import com.example.secureprofile.data.SecureTokenStore;
import com.example.secureprofile.model.AuthToken;
import com.example.secureprofile.model.UserProfile;
import com.example.secureprofile.util.SecureLog;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;

/**
 * Entry point. Every crypto / biometric operation is triggered by an explicit
 * user tap (save / load / logout) — there is no request-all-on-launch behaviour.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    // Short-lived token; scoped to the current session only.
    private static final long TOKEN_TTL_MILLIS = 15L * 60L * 1000L;          // 15 min
    // Profile retention window for offline reuse.
    private static final long PROFILE_TTL_MILLIS = 30L * 24L * 60L * 60L * 1000L; // 30 days

    private ProfileRepository profileRepository;
    private SecureTokenStore tokenStore;
    private BiometricAuthManager biometricAuthManager;

    private EditText etUserId;
    private EditText etName;
    private EditText etEmail;
    private EditText etToken;
    private TextView tvStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        profileRepository = new ProfileRepository(this);
        tokenStore = new SecureTokenStore(this);
        biometricAuthManager = new BiometricAuthManager(this);

        etUserId = findViewById(R.id.et_user_id);
        etName = findViewById(R.id.et_name);
        etEmail = findViewById(R.id.et_email);
        etToken = findViewById(R.id.et_token);
        tvStatus = findViewById(R.id.tv_status);

        // Each sensitive action is bound to a user-initiated callback.
        ((Button) findViewById(R.id.btn_save)).setOnClickListener(v -> onSaveClicked());
        ((Button) findViewById(R.id.btn_load)).setOnClickListener(v -> onLoadClicked());
        ((Button) findViewById(R.id.btn_logout)).setOnClickListener(v -> onLogoutClicked());
    }

    private void onSaveClicked() {
        final String userId = etUserId.getText().toString().trim();
        final String name = etName.getText().toString().trim();
        final String email = etEmail.getText().toString().trim();
        final String token = etToken.getText().toString().trim();

        if (userId.isEmpty() || token.isEmpty()) {
            toast("User ID and token are required");
            return;
        }
        if (!biometricAuthManager.canAuthenticate()) {
            toast("Set up a device biometric to secure your token");
            return;
        }

        try {
            // Persist only the minimal profile fields (email encrypted at rest).
            profileRepository.saveProfile(new UserProfile(userId, name, email), PROFILE_TTL_MILLIS);

            SecretKey tokenKey = KeystoreManager.getOrCreateTokenKey();
            Cipher encryptCipher = CryptoManager.initEncryptCipher(tokenKey);
            final AuthToken authToken =
                    new AuthToken(token, System.currentTimeMillis() + TOKEN_TTL_MILLIS);

            biometricAuthManager.authenticate(encryptCipher,
                    "Secure your session token",
                    "Authenticate to encrypt and store the token",
                    new BiometricAuthManager.Callback() {
                        @Override
                        public void onSuccess(Cipher cipher) {
                            try {
                                tokenStore.persistToken(cipher, authToken);
                                setStatus("Profile and token saved securely.");
                            } catch (Exception e) {
                                SecureLog.e(TAG, "persist failed: " + e.getClass().getSimpleName());
                                toast("Could not store token");
                            }
                        }

                        @Override
                        public void onError(CharSequence message) {
                            toast("Authentication cancelled");
                        }
                    });
        } catch (Exception e) {
            SecureLog.e(TAG, "save failed: " + e.getClass().getSimpleName());
            toast("Save failed");
        }
    }

    private void onLoadClicked() {
        final String userId = etUserId.getText().toString().trim();
        if (userId.isEmpty()) {
            toast("Enter a user ID to load");
            return;
        }

        try {
            final UserProfile profile = profileRepository.loadProfile(userId);
            if (profile == null) {
                setStatus("No valid (unexpired) profile stored.");
                return;
            }
            etName.setText(profile.getDisplayName());
            etEmail.setText(profile.getEmail());

            if (!tokenStore.hasToken()) {
                setStatus("Loaded " + profile.getDisplayName() + " (no cached token).");
                return;
            }

            byte[] iv = tokenStore.getStoredIv();
            SecretKey tokenKey = KeystoreManager.getOrCreateTokenKey();
            Cipher decryptCipher = CryptoManager.initDecryptCipher(tokenKey, iv);

            biometricAuthManager.authenticate(decryptCipher,
                    "Unlock stored session",
                    "Authenticate to reuse your saved token offline",
                    new BiometricAuthManager.Callback() {
                        @Override
                        public void onSuccess(Cipher cipher) {
                            try {
                                AuthToken loaded = tokenStore.readToken(cipher);
                                if (loaded == null) {
                                    setStatus("Token expired and was purged.");
                                } else {
                                    // Never log the raw token value.
                                    SecureLog.d(TAG, "token restored " + SecureLog.redact(loaded.getValue()));
                                    setStatus("Welcome back, " + profile.getDisplayName()
                                            + ". Offline session restored.");
                                }
                            } catch (Exception e) {
                                SecureLog.e(TAG, "read failed: " + e.getClass().getSimpleName());
                                toast("Could not read token");
                            }
                        }

                        @Override
                        public void onError(CharSequence message) {
                            toast("Authentication cancelled");
                        }
                    });
        } catch (Exception e) {
            SecureLog.e(TAG, "load failed: " + e.getClass().getSimpleName());
            toast("Load failed");
        }
    }

    private void onLogoutClicked() {
        // Systematic cleanup across every local storage location + key invalidation.
        try {
            tokenStore.clear();
            profileRepository.clearAll();
            KeystoreManager.deleteKey(KeystoreManager.KEY_ALIAS_TOKEN);
            KeystoreManager.deleteKey(KeystoreManager.KEY_ALIAS_PROFILE);

            etUserId.setText("");
            etName.setText("");
            etEmail.setText("");
            etToken.setText("");
            setStatus("Logged out. All local data and keys cleared.");
        } catch (Exception e) {
            SecureLog.e(TAG, "logout failed: " + e.getClass().getSimpleName());
            toast("Logout failed");
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Drop any in-flight biometric session to avoid stale auth state.
        biometricAuthManager.cancel();
    }

    private void setStatus(String message) {
        tvStatus.setText(message);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
