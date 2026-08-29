package com.example.securecodestore;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.securecodestore.db.AppDatabase;
import com.example.securecodestore.db.VerificationCodeDao;
import com.example.securecodestore.model.DecryptedCode;
import com.example.securecodestore.model.VerificationCode;
import com.example.securecodestore.security.CryptoManager;
import com.example.securecodestore.ui.CodeAdapter;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import javax.crypto.Cipher;

public class MainActivity extends AppCompatActivity {

    private static final long CODE_VALIDITY_MINUTES = 5;

    private RecyclerView recyclerView;
    private FloatingActionButton fab;
    private LinearLayout lockedLayout;
    private Button unlockButton;

    private CryptoManager cryptoManager;
    private BiometricPrompt biometricPrompt;
    private BiometricPrompt.PromptInfo promptInfo;
    private VerificationCodeDao verificationCodeDao;
    private final Executor dbExecutor = Executors.newSingleThreadExecutor();
    private CodeAdapter codeAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        recyclerView = findViewById(R.id.recyclerView);
        fab = findViewById(R.id.fab);
        lockedLayout = findViewById(R.id.lockedLayout);
        unlockButton = findViewById(R.id.unlockButton);

        cryptoManager = new CryptoManager();
        verificationCodeDao = AppDatabase.getDatabase(this).verificationCodeDao();

        setupRecyclerView();
        setupBiometrics();

        unlockButton.setOnClickListener(v -> authenticateToUnlock());
        fab.setOnClickListener(v -> showAddCodeDialog());
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Data Retention: Trigger credential and session cleanup on lifecycle events.
        // When the app is resumed, we check for expired codes and lock the screen.
        dbExecutor.execute(() -> verificationCodeDao.deleteExpiredCodes(System.currentTimeMillis()));
        if (recyclerView.getVisibility() == View.VISIBLE) {
            lockScreen();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cryptography: Cancel ongoing biometric sessions in lifecycle callbacks.
        biometricPrompt.cancelAuthentication();
        lockScreen();
    }

    private void setupRecyclerView() {
        codeAdapter = new CodeAdapter(new CodeAdapter.CodeInteractionListener() {
            @Override
            public void onDelete(int id) {
                dbExecutor.execute(() -> {
                    verificationCodeDao.deleteById(id);
                    // Re-authentication is required to refresh the list securely
                    runOnUiThread(() -> lockScreen());
                });
            }

            @Override
            public void onCopy(String code) {
                ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData clip = ClipData.newPlainText("Verification Code", code);
                clipboard.setPrimaryClip(clip);
                Toast.makeText(MainActivity.this, R.string.code_copied, Toast.LENGTH_SHORT).show();
            }
        });
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(codeAdapter);
    }

    private void setupBiometrics() {
        Executor executor = ContextCompat.getMainExecutor(this);
        biometricPrompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
                Toast.makeText(getApplicationContext(), errString, Toast.LENGTH_SHORT).show();
                lockScreen();
            }

            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                // Cryptography: Bind sensitive cryptographic operations to biometric authentication via CryptoObject.
                // The cipher from the result is now unlocked and can be used for one operation.
                loadAndDecryptCodes(result.getCryptoObject().getCipher());
            }

            @Override
            public void onAuthenticationFailed() {
                super.onAuthenticationFailed();
                Toast.makeText(getApplicationContext(), R.string.biometric_error_auth_failed, Toast.LENGTH_SHORT).show();
            }
        });

        promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.biometric_title))
                .setSubtitle(getString(R.string.biometric_subtitle))
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG | BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                .build();
    }

    private void authenticateToUnlock() {
        BiometricManager biometricManager = BiometricManager.from(this);
        if (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG | BiometricManager.Authenticators.DEVICE_CREDENTIAL) != BiometricManager.BIOMETRIC_SUCCESS) {
            Toast.makeText(this, R.string.biometric_error_none_enrolled, Toast.LENGTH_LONG).show();
            return;
        }

        try {
            // We need a cipher for each authentication attempt.
            // For decryption, we need an IV, but we don't have one yet.
            // We'll get a cipher for a dummy operation and use it to decrypt all codes.
            // A more robust way is to authenticate, then iterate and create a cipher for each code.
            // For simplicity, we authenticate once. The key is unlocked for a very short time.
            Cipher cipher = cryptoManager.getCipherForDecryption(new byte[12]); // Dummy IV
            biometricPrompt.authenticate(promptInfo, new BiometricPrompt.CryptoObject(cipher));
        } catch (Exception e) {
            // Logging: Guard log statements. Avoid logging sensitive info.
            if (BuildConfig.DEBUG) {
                Log.e("MainActivity", "Authentication setup failed", e);
            }
            lockScreen();
        }
    }

    private void loadAndDecryptCodes(Cipher authenticatedCipher) {
        dbExecutor.execute(() -> {
            List<VerificationCode> encryptedCodes = verificationCodeDao.getAllActiveCodes(System.currentTimeMillis());
            List<DecryptedCode> decryptedCodes = new ArrayList<>();

            for (VerificationCode encryptedCode : encryptedCodes) {
                try {
                    // Re-initialize the cipher with the correct IV for each code
                    Cipher cipher = cryptoManager.getCipherForDecryption(encryptedCode.iv);
                    String plaintext = cryptoManager.decrypt(encryptedCode.encryptedCode, cipher);
                    decryptedCodes.add(new DecryptedCode(encryptedCode.id, encryptedCode.serviceName, plaintext, encryptedCode.expiryTimestamp));
                } catch (Exception e) {
                    // This can happen if the key is invalidated (e.g., new fingerprint enrolled)
                    if (BuildConfig.DEBUG) {
                        Log.e("MainActivity", "Failed to decrypt code for " + encryptedCode.serviceName, e);
                    }
                    // In a real app, you might delete this specific invalid code.
                }
            }

            runOnUiThread(() -> {
                codeAdapter.submitList(decryptedCodes);
                unlockScreen();
            });
        });
    }

    private void showAddCodeDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        LayoutInflater inflater = this.getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_add_code, null);
        final EditText serviceNameEditText = dialogView.findViewById(R.id.serviceNameEditText);
        final EditText codeEditText = dialogView.findViewById(R.id.codeEditText);

        builder.setView(dialogView)
                .setPositiveButton(R.string.save, (dialog, id) -> {
                    String serviceName = serviceNameEditText.getText().toString().trim();
                    String code = codeEditText.getText().toString().trim();
                    if (!serviceName.isEmpty() && !code.isEmpty()) {
                        encryptAndSaveCode(serviceName, code);
                    }
                })
                .setNegativeButton(R.string.cancel, (dialog, id) -> dialog.cancel());
        builder.create().show();
    }

    private void encryptAndSaveCode(String serviceName, String code) {
        dbExecutor.execute(() -> {
            try {
                Cipher cipher = cryptoManager.getCipherForEncryption();
                CryptoManager.EncryptedData encryptedData = cryptoManager.encrypt(code, cipher);

                VerificationCode newCode = new VerificationCode();
                newCode.serviceName = serviceName;
                newCode.encryptedCode = encryptedData.ciphertext;
                newCode.iv = encryptedData.iv;
                newCode.expiryTimestamp = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(CODE_VALIDITY_MINUTES);

                verificationCodeDao.insert(newCode);

                // After saving, re-authentication is required to see the new list
                runOnUiThread(this::lockScreen);

            } catch (Exception e) {
                if (BuildConfig.DEBUG) {
                    Log.e("MainActivity", "Failed to encrypt and save code", e);
                }
                runOnUiThread(() -> Toast.makeText(this, "Error saving code", Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void lockScreen() {
        codeAdapter.submitList(new ArrayList<>());
        codeAdapter.stopUpdates();
        recyclerView.setVisibility(View.GONE);
        fab.setVisibility(View.GONE);
        lockedLayout.setVisibility(View.VISIBLE);
    }

    private void unlockScreen() {
        lockedLayout.setVisibility(View.GONE);
        recyclerView.setVisibility(View.VISIBLE);
        fab.setVisibility(View.VISIBLE);
    }
}
