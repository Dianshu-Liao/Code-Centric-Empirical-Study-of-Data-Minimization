package com.example;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricPrompt;

import javax.crypto.Cipher;

/**
 * Main Activity demonstrating secure local session management, biometric authentication,
 * hardware-backed secret encryption, and strict data minimization compliance.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    private SecureSessionManager sessionManager;
    private BiometricAuthHelper biometricHelper;
    private CryptoManager cryptoManager;

    private EditText userIdInput;
    private EditText secretInput;
    private Button loginButton;
    private Button logoutButton;
    private Button biometricUnlockButton;

    private TextView sessionStatusTextView;
    private TextView timerTextView;
    private TextView secretDisplayTextView;
    private LinearLayout activeSessionPanel;
    private LinearLayout loginPanel;

    private CountDownTimer countDownTimer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SecureSessionManager(this);
        biometricHelper = new BiometricAuthHelper(this);
        cryptoManager = new CryptoManager();

        setContentView(createProgrammaticUi());
        updateUiState();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Check time-based expiry on lifecycle resume
        sessionManager.checkAndPurgeIfExpired();
        updateUiState();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel ongoing biometric prompt to prevent stale authentication state
        biometricHelper.cancelAuthentication();
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
    }

    private View createProgrammaticUi() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);

        LinearLayout mainLayout = new LinearLayout(this);
        mainLayout.setOrientation(LinearLayout.VERTICAL);
        mainLayout.setPadding(48, 64, 48, 64);
        mainLayout.setBackgroundColor(Color.parseColor("#F8F9FA"));

        // Header Title
        TextView titleText = new TextView(this);
        titleText.setText("Session Guardian");
        titleText.setTextSize(24);
        titleText.setTypeface(Typeface.DEFAULT_BOLD);
        titleText.setTextColor(Color.parseColor("#1F1F1F"));
        titleText.setGravity(Gravity.CENTER);
        mainLayout.addView(titleText);

        // Subtitle
        TextView subTitle = new TextView(this);
        subTitle.setText("Encrypted Local Session & Auth Vault");
        subTitle.setTextSize(14);
        subTitle.setTextColor(Color.parseColor("#5F6368"));
        subTitle.setGravity(Gravity.CENTER);
        subTitle.setPadding(0, 8, 0, 48);
        mainLayout.addView(subTitle);

        // Session Status Indicator
        sessionStatusTextView = new TextView(this);
        sessionStatusTextView.setTextSize(14);
        sessionStatusTextView.setTypeface(Typeface.DEFAULT_BOLD);
        sessionStatusTextView.setPadding(24, 16, 24, 16);
        sessionStatusTextView.setGravity(Gravity.CENTER);
        mainLayout.addView(sessionStatusTextView);

        // Countdown Timer View
        timerTextView = new TextView(this);
        timerTextView.setTextSize(13);
        timerTextView.setTextColor(Color.parseColor("#D93025"));
        timerTextView.setGravity(Gravity.CENTER);
        timerTextView.setPadding(0, 8, 0, 32);
        mainLayout.addView(timerTextView);

        // Login Panel
        loginPanel = new LinearLayout(this);
        loginPanel.setOrientation(LinearLayout.VERTICAL);

        userIdInput = new EditText(this);
        userIdInput.setHint("User Identifier (e.g. user_alice)");
        userIdInput.setPadding(32, 32, 32, 32);
        userIdInput.setBackgroundColor(Color.WHITE);
        loginPanel.addView(userIdInput);

        View spacer1 = new View(this);
        spacer1.setMinimumHeight(24);
        loginPanel.addView(spacer1);

        secretInput = new EditText(this);
        secretInput.setHint("Sensitive Token / Auth Secret");
        secretInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        secretInput.setPadding(32, 32, 32, 32);
        secretInput.setBackgroundColor(Color.WHITE);
        loginPanel.addView(secretInput);

        View spacer2 = new View(this);
        spacer2.setMinimumHeight(32);
        loginPanel.addView(spacer2);

        loginButton = new Button(this);
        loginButton.setText("Initialize Secure Session");
        loginButton.setBackgroundColor(Color.parseColor("#0B57D0"));
        loginButton.setTextColor(Color.WHITE);
        loginButton.setOnClickListener(v -> handleLogin());
        loginPanel.addView(loginButton);

        mainLayout.addView(loginPanel);

        // Active Session Panel
        activeSessionPanel = new LinearLayout(this);
        activeSessionPanel.setOrientation(LinearLayout.VERTICAL);
        activeSessionPanel.setVisibility(View.GONE);

        biometricUnlockButton = new Button(this);
        biometricUnlockButton.setText("Authenticate with Biometrics (Class 3)");
        biometricUnlockButton.setBackgroundColor(Color.parseColor("#146C2E"));
        biometricUnlockButton.setTextColor(Color.WHITE);
        biometricUnlockButton.setOnClickListener(v -> handleBiometricUnlock());
        activeSessionPanel.addView(biometricUnlockButton);

        View spacer3 = new View(this);
        spacer3.setMinimumHeight(24);
        activeSessionPanel.addView(spacer3);

        secretDisplayTextView = new TextView(this);
        secretDisplayTextView.setText("Vault Status: Locked. Biometric verification required.");
        secretDisplayTextView.setTextSize(14);
        secretDisplayTextView.setPadding(32, 32, 32, 32);
        secretDisplayTextView.setBackgroundColor(Color.parseColor("#E8EAED"));
        secretDisplayTextView.setTextColor(Color.parseColor("#3C4043"));
        activeSessionPanel.addView(secretDisplayTextView);

        View spacer4 = new View(this);
        spacer4.setMinimumHeight(48);
        activeSessionPanel.addView(spacer4);

        logoutButton = new Button(this);
        logoutButton.setText("Logout & Invalidate Keystore Keys");
        logoutButton.setBackgroundColor(Color.parseColor("#B3261E"));
        logoutButton.setTextColor(Color.WHITE);
        logoutButton.setOnClickListener(v -> handleLogout());
        activeSessionPanel.addView(logoutButton);

        mainLayout.addView(activeSessionPanel);

        scrollView.addView(mainLayout);
        return scrollView;
    }

    private void handleLogin() {
        String userId = userIdInput.getText().toString().trim();
        String secret = secretInput.getText().toString().trim();

        if (userId.isEmpty() || secret.isEmpty()) {
            Toast.makeText(this, "Please enter user identifier and secret token.", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean success = sessionManager.createSession(userId, secret);
        if (success) {
            userIdInput.setText("");
            secretInput.setText("");
            AppLogger.i(TAG, "Session initialized successfully.");
            updateUiState();
        } else {
            Toast.makeText(this, "Failed to initialize encrypted session.", Toast.LENGTH_SHORT).show();
        }
    }

    private void handleBiometricUnlock() {
        if (!biometricHelper.canAuthenticate()) {
            // Fallback: direct decryption if biometric hardware unavailable
            String secret = sessionManager.getDecryptedAuthSecret();
            if (secret != null) {
                secretDisplayTextView.setText("Vault Secret Decrypted:\n" + secret);
            }
            return;
        }

        Cipher cipher = cryptoManager.getCipherForBiometric("vault_master_key", Cipher.DECRYPT_MODE, null);
        biometricHelper.authenticateWithCrypto(cipher, new BiometricAuthHelper.BiometricCallback() {
            @Override
            public void onSuccess(BiometricPrompt.CryptoObject cryptoObject) {
                String secret = sessionManager.getDecryptedAuthSecret();
                if (secret != null) {
                    secretDisplayTextView.setText("Vault Secret (Biometrically Unlocked):\n" + secret);
                    Toast.makeText(MainActivity.this, "Access Granted", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onError(String errorMessage) {
                Toast.makeText(MainActivity.this, "Authentication Error: " + errorMessage, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onFailed() {
                Toast.makeText(MainActivity.this, "Biometric Verification Failed", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void handleLogout() {
        sessionManager.logout();
        secretDisplayTextView.setText("Vault Status: Locked.");
        updateUiState();
        Toast.makeText(this, "Session terminated and keys purged.", Toast.LENGTH_SHORT).show();
    }

    private void updateUiState() {
        boolean isActive = sessionManager.isSessionActive();

        if (isActive) {
            loginPanel.setVisibility(View.GONE);
            activeSessionPanel.setVisibility(View.VISIBLE);

            String activeUser = sessionManager.getActiveUserId();
            sessionStatusTextView.setText("Status: ACTIVE SESSION (" + activeUser + ")");
            sessionStatusTextView.setTextColor(Color.parseColor("#146C2E"));

            startCountdownTimer();
        } else {
            loginPanel.setVisibility(View.VISIBLE);
            activeSessionPanel.setVisibility(View.GONE);

            sessionStatusTextView.setText("Status: NO ACTIVE SESSION");
            sessionStatusTextView.setTextColor(Color.parseColor("#5F6368"));
            timerTextView.setText("");

            if (countDownTimer != null) {
                countDownTimer.cancel();
            }
        }
    }

    private void startCountdownTimer() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }

        long remainingSec = sessionManager.getRemainingSessionSeconds();
        countDownTimer = new CountDownTimer(remainingSec * 1000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long sec = millisUntilFinished / 1000;
                long min = sec / 60;
                long rSec = sec % 60;
                timerTextView.setText(String.format("Session expires in: %02d:%02d", min, rSec));
            }

            @Override
            public void onFinish() {
                sessionManager.checkAndPurgeIfExpired();
                updateUiState();
            }
        }.start();
    }
}
