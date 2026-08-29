package com.example.otpvault;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Base64;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.otpvault.crypto.CryptoManager;
import com.example.otpvault.data.OtpEntry;
import com.example.otpvault.data.OtpRepository;
import com.example.otpvault.ui.OtpAdapter;
import com.example.otpvault.util.SecureLog;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.concurrent.Executor;

import javax.crypto.Cipher;

/**
 * Single-screen vault for temporarily storing one-time verification codes.
 *
 * Compliance notes (biometric / lifecycle):
 * <ul>
 *     <li>Encryption and decryption are bound to a live {@code BiometricPrompt}
 *         session via a {@code CryptoObject}; codes are only readable after a fresh
 *         Class-3 biometric (or strong) authentication.</li>
 *     <li>{@link BiometricPrompt} is used (never the deprecated FingerprintManager).</li>
 *     <li>Raw biometric data is never accessed; only the platform callback result.</li>
 *     <li>Any in-flight biometric session is cancelled in {@link #onPause()}.</li>
 *     <li>Expired records are purged on resume (time-based expiry).</li>
 * </ul>
 */
public final class MainActivity extends AppCompatActivity implements OtpAdapter.Listener {

    // Verification codes are short-lived; keep them only as long as a login flow needs.
    private static final long CODE_TTL_MILLIS = 5 * 60 * 1000L;

    private OtpRepository repository;
    private CryptoManager cryptoManager;
    private OtpAdapter adapter;
    private Executor executor;
    private BiometricPrompt activePrompt;

    private EditText labelInput;
    private EditText codeInput;
    private TextView statusView;

    private final Handler refreshHandler = new Handler(Looper.getMainLooper());
    private final Runnable refreshTick = new Runnable() {
        @Override
        public void run() {
            reloadList();
            refreshHandler.postDelayed(this, 1000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repository = new OtpRepository(this);
        executor = ContextCompat.getMainExecutor(this);

        try {
            cryptoManager = new CryptoManager();
        } catch (Exception e) {
            SecureLog.e("Crypto init failed", e);
            Toast.makeText(this, R.string.error_secure_hardware, Toast.LENGTH_LONG).show();
        }

        labelInput = findViewById(R.id.label_input);
        codeInput = findViewById(R.id.code_input);
        statusView = findViewById(R.id.status_view);

        adapter = new OtpAdapter(this);
        RecyclerView list = findViewById(R.id.otp_list);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        Button saveButton = findViewById(R.id.save_button);
        saveButton.setOnClickListener(this::onSaveClicked);

        Button clearButton = findViewById(R.id.clear_all_button);
        clearButton.setOnClickListener(this::onClearAllClicked);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Time-based expiry cleanup, then refresh the visible list every second.
        repository.deleteExpired(System.currentTimeMillis());
        refreshHandler.post(refreshTick);
    }

    @Override
    protected void onPause() {
        super.onPause();
        refreshHandler.removeCallbacks(refreshTick);
        // Cancel any stale biometric session so no authentication state lingers.
        if (activePrompt != null) {
            activePrompt.cancelAuthentication();
            activePrompt = null;
        }
    }

    // ------------------------------------------------------------------ save

    private void onSaveClicked(View v) {
        if (cryptoManager == null) {
            return;
        }
        final String label = labelInput.getText().toString().trim();
        final String code = codeInput.getText().toString().trim();
        if (TextUtils.isEmpty(label) || TextUtils.isEmpty(code)) {
            Toast.makeText(this, R.string.error_missing_fields, Toast.LENGTH_SHORT).show();
            return;
        }

        final Cipher cipher;
        try {
            cipher = cryptoManager.createEncryptCipher();
        } catch (Exception e) {
            SecureLog.e("Encrypt cipher init failed", e);
            Toast.makeText(this, R.string.error_secure_hardware, Toast.LENGTH_LONG).show();
            return;
        }

        // User-initiated: authentication is requested only after the user taps Save.
        authenticate(cipher, R.string.prompt_save_title, result -> {
            Cipher authorized = result.getCryptoObject() == null
                    ? null : result.getCryptoObject().getCipher();
            if (authorized == null) {
                return;
            }
            byte[] plaintext = code.getBytes(StandardCharsets.UTF_8);
            try {
                byte[] ciphertext = authorized.doFinal(plaintext);
                byte[] iv = authorized.getIV();
                long now = System.currentTimeMillis();
                repository.insert(
                        label,
                        Base64.encodeToString(iv, Base64.NO_WRAP),
                        Base64.encodeToString(ciphertext, Base64.NO_WRAP),
                        now,
                        now + CODE_TTL_MILLIS);
                labelInput.setText("");
                codeInput.setText("");
                statusView.setText(R.string.status_saved);
                reloadList();
            } catch (Exception e) {
                SecureLog.e("Encryption failed", e);
                Toast.makeText(this, R.string.error_generic, Toast.LENGTH_SHORT).show();
            } finally {
                Arrays.fill(plaintext, (byte) 0);
            }
        });
    }

    // ---------------------------------------------------------------- reveal

    @Override
    public void onReveal(OtpEntry entry) {
        if (cryptoManager == null) {
            return;
        }
        OtpEntry payload = repository.findPayloadById(entry.id, System.currentTimeMillis());
        if (payload == null) {
            Toast.makeText(this, R.string.status_expired, Toast.LENGTH_SHORT).show();
            reloadList();
            return;
        }

        final byte[] iv = Base64.decode(payload.ivBase64, Base64.NO_WRAP);
        final byte[] ciphertext = Base64.decode(payload.ciphertextBase64, Base64.NO_WRAP);

        final Cipher cipher;
        try {
            cipher = cryptoManager.createDecryptCipher(iv);
        } catch (Exception e) {
            SecureLog.e("Decrypt cipher init failed", e);
            Toast.makeText(this, R.string.error_generic, Toast.LENGTH_SHORT).show();
            return;
        }

        // User-initiated reveal gated by a fresh biometric authentication.
        authenticate(cipher, R.string.prompt_reveal_title, result -> {
            Cipher authorized = result.getCryptoObject() == null
                    ? null : result.getCryptoObject().getCipher();
            if (authorized == null) {
                return;
            }
            byte[] plaintext = null;
            try {
                plaintext = authorized.doFinal(ciphertext);
                String code = new String(plaintext, StandardCharsets.UTF_8);
                // Shown only transiently to the authenticated user; never logged.
                Toast.makeText(this, getString(R.string.reveal_format, payload.label, code),
                        Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                SecureLog.e("Decryption failed", e);
                Toast.makeText(this, R.string.error_generic, Toast.LENGTH_SHORT).show();
            } finally {
                if (plaintext != null) {
                    Arrays.fill(plaintext, (byte) 0);
                }
            }
        });
    }

    @Override
    public void onDelete(OtpEntry entry) {
        repository.delete(entry.id);
        reloadList();
    }

    // ------------------------------------------------------------- clear all

    private void onClearAllClicked(View v) {
        // Logout / credential-reset cleanup: wipe all records and invalidate the key.
        repository.deleteAll();
        try {
            cryptoManager.deleteKey();
        } catch (Exception e) {
            SecureLog.e("Key invalidation failed", e);
        }
        statusView.setText(R.string.status_cleared);
        reloadList();
    }

    // ------------------------------------------------------------- internals

    private interface AuthAction {
        void onAuthenticated(BiometricPrompt.AuthenticationResult result);
    }

    private void authenticate(Cipher cipher, int titleRes, AuthAction action) {
        BiometricManager manager = BiometricManager.from(this);
        int status = manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG);
        if (status != BiometricManager.BIOMETRIC_SUCCESS) {
            Toast.makeText(this, R.string.error_no_biometric, Toast.LENGTH_LONG).show();
            return;
        }

        activePrompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                activePrompt = null;
                action.onAuthenticated(result);
            }

            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                activePrompt = null;
                SecureLog.w("Auth error code " + errorCode);
            }
        });

        BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(titleRes))
                .setSubtitle(getString(R.string.prompt_subtitle))
                .setNegativeButtonText(getString(R.string.cancel))
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .build();

        activePrompt.authenticate(info, new BiometricPrompt.CryptoObject(cipher));
    }

    private void reloadList() {
        adapter.submit(repository.queryActive(System.currentTimeMillis()));
    }
}
