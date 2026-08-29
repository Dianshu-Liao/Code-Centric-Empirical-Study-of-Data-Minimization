package com.example.financedashboard;

import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.financedashboard.data.AccountRepository;
import com.example.financedashboard.model.Account;
import com.example.financedashboard.security.BiometricAuthManager;
import com.example.financedashboard.security.CryptoManager;
import com.example.financedashboard.session.RetentionPolicyManager;
import com.example.financedashboard.session.SessionRepository;

import java.security.GeneralSecurityException;
import java.util.List;

import javax.crypto.Cipher;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private static final long SESSION_TTL_MS = 15 * 60 * 1000;

    private EditText accountNameInput;
    private EditText accountTypeInput;
    private EditText accountNumberInput;
    private EditText accountBalanceInput;
    private TextView outputView;

    private AccountRepository accountRepository;
    private SessionRepository sessionRepository;
    private RetentionPolicyManager retentionPolicyManager;
    private CryptoManager cryptoManager;
    private BiometricAuthManager biometricAuthManager;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        cryptoManager = new CryptoManager();
        accountRepository = new AccountRepository(this, cryptoManager);
        sessionRepository = new SessionRepository(this, cryptoManager);
        retentionPolicyManager = new RetentionPolicyManager(this);
        biometricAuthManager = new BiometricAuthManager();

        accountNameInput = findViewById(R.id.inputAccountName);
        accountTypeInput = findViewById(R.id.inputAccountType);
        accountNumberInput = findViewById(R.id.inputAccountNumber);
        accountBalanceInput = findViewById(R.id.inputBalance);
        outputView = findViewById(R.id.textOutput);

        Button saveAccountBtn = findViewById(R.id.buttonSaveAccount);
        Button createSessionBtn = findViewById(R.id.buttonCreateSession);
        Button unlockSessionBtn = findViewById(R.id.buttonUnlockSession);
        Button refreshBtn = findViewById(R.id.buttonRefresh);
        Button logoutBtn = findViewById(R.id.buttonLogout);

        saveAccountBtn.setOnClickListener(v -> saveAccount());
        createSessionBtn.setOnClickListener(v -> createSession());
        unlockSessionBtn.setOnClickListener(v -> unlockSessionWithBiometric());
        refreshBtn.setOnClickListener(v -> refreshDashboard());
        logoutBtn.setOnClickListener(v -> logout());

        retentionPolicyManager.cleanupExpiredData();
        refreshDashboard();
    }

    @Override
    protected void onPause() {
        super.onPause();
        biometricAuthManager.cancel();
    }

    private void saveAccount() {
        String name = safeTrim(accountNameInput.getText().toString());
        String type = safeTrim(accountTypeInput.getText().toString());
        String number = safeTrim(accountNumberInput.getText().toString());
        String balanceRaw = safeTrim(accountBalanceInput.getText().toString());

        if (name.isEmpty() || type.isEmpty() || number.isEmpty() || balanceRaw.isEmpty()) {
            outputView.setText("Please fill all account fields.");
            return;
        }

        try {
            long balanceCents = (long) (Double.parseDouble(balanceRaw) * 100L);
            accountRepository.saveAccount(name, type, balanceCents, number);
            outputView.setText("Account saved securely.");
            refreshDashboard();
        } catch (NumberFormatException e) {
            outputView.setText("Invalid balance format.");
        } catch (GeneralSecurityException e) {
            outputView.setText("Unable to encrypt account data.");
            secureLog("Encryption error", e);
        }
    }

    private void createSession() {
        try {
            String shortLivedToken = "token_" + System.currentTimeMillis();
            sessionRepository.createSession(shortLivedToken, SESSION_TTL_MS);
            outputView.setText("Session created with 15-minute expiry.");
        } catch (GeneralSecurityException e) {
            outputView.setText("Unable to create secure session.");
            secureLog("Session creation error", e);
        }
    }

    private void unlockSessionWithBiometric() {
        if (!BiometricAuthManager.isBiometricReady(this)) {
            outputView.setText("Biometric auth is not available on this device.");
            return;
        }

        try {
            Cipher cipher = cryptoManager.buildBiometricCipherForSession();
            biometricAuthManager.authenticateForSessionUnlock(this, cipher, new BiometricAuthManager.Callback() {
                @Override
                public void onAuthenticated() {
                    try {
                        String token = sessionRepository.getTokenIfValid();
                        outputView.setText(token == null ? "No active session." : "Session unlocked.");
                    } catch (GeneralSecurityException e) {
                        outputView.setText("Session decryption failed.");
                        secureLog("Session decrypt error", e);
                    }
                }

                @Override
                public void onError(String message) {
                    outputView.setText("Auth failed: " + message);
                }
            });
        } catch (GeneralSecurityException e) {
            outputView.setText("Unable to initialize biometric crypto.");
            secureLog("Biometric crypto error", e);
        }
    }

    private void refreshDashboard() {
        List<Account> accounts = accountRepository.listRecentAccounts(20);
        StringBuilder builder = new StringBuilder();
        builder.append("Session valid: ").append(sessionRepository.isSessionValid()).append('\n');
        builder.append("Accounts:\n");
        for (Account account : accounts) {
            builder.append("- ")
                    .append(account.getName())
                    .append(" (")
                    .append(account.getType())
                    .append(") balance=")
                    .append(account.getBalanceCents() / 100.0)
                    .append('\n');
        }
        if (accounts.isEmpty()) {
            builder.append("(none)");
        }
        outputView.setText(builder.toString());
    }

    private void logout() {
        sessionRepository.clearSession();
        retentionPolicyManager.wipeAllOnLogout();
        try {
            cryptoManager.invalidateAllKeys();
        } catch (GeneralSecurityException e) {
            secureLog("Key invalidation error", e);
        }
        outputView.setText("Logged out. Sensitive data cleaned.");
    }

    private void secureLog(String message, Throwable throwable) {
        if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, message, throwable);
        }
    }

    private static String safeTrim(String value) {
        return value == null ? "" : value.trim();
    }
}
