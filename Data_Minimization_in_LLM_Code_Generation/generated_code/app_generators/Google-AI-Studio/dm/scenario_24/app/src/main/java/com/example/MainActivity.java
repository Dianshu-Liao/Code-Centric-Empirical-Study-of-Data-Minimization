package com.example;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.fragment.app.FragmentActivity;

import javax.crypto.Cipher;

/**
 * Main Activity demonstrating Passwordless Biometric Sign-In with Hardware-backed AndroidKeyStore.
 * Complies strictly with Data Minimization and Biometric Authentication Guidelines.
 */
public class MainActivity extends FragmentActivity {

    private static final String TAG = "MainActivity";

    private SecurityManager securityManager;
    private SessionRepository sessionRepository;
    private BiometricAuthHelper biometricAuthHelper;

    private TextView tvAppTitle;
    private TextView tvStatusHeader;
    private TextView tvStatusDetail;
    private TextView tvSecurityAudit;

    private EditText etUsername;
    private EditText etPassword;

    private Button btnEnrollBiometrics;
    private Button btnBiometricSignIn;
    private Button btnPasswordSignIn;
    private Button btnLogout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        securityManager = new SecurityManager();
        sessionRepository = new SessionRepository(this);
        biometricAuthHelper = new BiometricAuthHelper(this);

        View rootView = buildUserInterface();
        setContentView(rootView);

        setupClickListeners();
        updateUiState();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Check session validity upon returning to activity
        if (!sessionRepository.isSessionValid()) {
            updateUiState();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel ongoing biometric prompt session to prevent stale authentication state
        biometricAuthHelper.cancelAuthentication();
    }

    private View buildUserInterface() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        scrollView.setBackgroundColor(Color.parseColor("#F8F9FA"));

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dpToPx(24), dpToPx(32), dpToPx(24), dpToPx(32));
        container.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Header Title
        tvAppTitle = new TextView(this);
        tvAppTitle.setText("Passwordless Biometric Auth");
        tvAppTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        tvAppTitle.setTypeface(null, Typeface.BOLD);
        tvAppTitle.setTextColor(Color.parseColor("#1F2937"));
        tvAppTitle.setGravity(Gravity.CENTER);
        container.addView(tvAppTitle);

        TextView tvSubtitle = new TextView(this);
        tvSubtitle.setText("Secure AndroidKeyStore + BiometricPrompt Integration");
        tvSubtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tvSubtitle.setTextColor(Color.parseColor("#6B7280"));
        tvSubtitle.setGravity(Gravity.CENTER);
        tvSubtitle.setPadding(0, dpToPx(4), 0, dpToPx(20));
        container.addView(tvSubtitle);

        // Status Card Panel
        LinearLayout statusCard = new LinearLayout(this);
        statusCard.setOrientation(LinearLayout.VERTICAL);
        statusCard.setBackgroundColor(Color.WHITE);
        statusCard.setPadding(dpToPx(16), dpToPx(16), dpToPx(16), dpToPx(16));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardParams.setMargins(0, 0, 0, dpToPx(20));
        statusCard.setLayoutParams(cardParams);

        tvStatusHeader = new TextView(this);
        tvStatusHeader.setText("Status: Logged Out");
        tvStatusHeader.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        tvStatusHeader.setTypeface(null, Typeface.BOLD);
        tvStatusHeader.setTextColor(Color.parseColor("#1F2937"));
        statusCard.addView(tvStatusHeader);

        tvStatusDetail = new TextView(this);
        tvStatusDetail.setText("Enrolled biometric sign-in available");
        tvStatusDetail.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tvStatusDetail.setTextColor(Color.parseColor("#4B5563"));
        tvStatusDetail.setPadding(0, dpToPx(6), 0, 0);
        statusCard.addView(tvStatusDetail);

        container.addView(statusCard);

        // Inputs Panel
        etUsername = new EditText(this);
        etUsername.setHint("Username / Email");
        etUsername.setText("user@example.com");
        etUsername.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        etUsername.setPadding(dpToPx(12), dpToPx(12), dpToPx(12), dpToPx(12));
        etUsername.setBackgroundColor(Color.WHITE);
        LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        inputParams.setMargins(0, 0, 0, dpToPx(12));
        etUsername.setLayoutParams(inputParams);
        container.addView(etUsername);

        etPassword = new EditText(this);
        etPassword.setHint("Password");
        etPassword.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        etPassword.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        etPassword.setPadding(dpToPx(12), dpToPx(12), dpToPx(12), dpToPx(12));
        etPassword.setBackgroundColor(Color.WHITE);
        etPassword.setLayoutParams(inputParams);
        container.addView(etPassword);

        // Buttons
        btnBiometricSignIn = createStyledButton("Sign In with Biometrics", "#2563EB", Color.WHITE);
        container.addView(btnBiometricSignIn);

        btnEnrollBiometrics = createStyledButton("Enroll Biometric Sign-In", "#059669", Color.WHITE);
        container.addView(btnEnrollBiometrics);

        btnPasswordSignIn = createStyledButton("Sign In with Password", "#4B5563", Color.WHITE);
        container.addView(btnPasswordSignIn);

        btnLogout = createStyledButton("Logout & Invalidate Keys", "#DC2626", Color.WHITE);
        container.addView(btnLogout);

        // Compliance Audit Info Box
        tvSecurityAudit = new TextView(this);
        tvSecurityAudit.setText("Security Audit:\n• Hardware Key: AES-256 GCM in AndroidKeyStore\n• Biometric Class 3 Enforced\n• Zero raw biometric data storage\n• Automatic session TTL & backup exclusion");
        tvSecurityAudit.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvSecurityAudit.setTextColor(Color.parseColor("#6B7280"));
        tvSecurityAudit.setPadding(dpToPx(12), dpToPx(16), dpToPx(12), dpToPx(12));
        container.addView(tvSecurityAudit);

        scrollView.addView(container);
        return scrollView;
    }

    private Button createStyledButton(String text, String bgColorHex, int textColor) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextColor(textColor);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        button.setTypeface(null, Typeface.BOLD);
        button.setBackgroundColor(Color.parseColor(bgColorHex));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, dpToPx(12));
        button.setLayoutParams(params);
        return button;
    }

    private void setupClickListeners() {
        btnEnrollBiometrics.setOnClickListener(v -> handleEnrollBiometrics());
        btnBiometricSignIn.setOnClickListener(v -> handleBiometricSignIn());
        btnPasswordSignIn.setOnClickListener(v -> handlePasswordSignIn());
        btnLogout.setOnClickListener(v -> handleLogout());
    }

    /**
     * Initial authentication & enrollment of biometric credentials.
     */
    private void handleEnrollBiometrics() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(username) || TextUtils.isEmpty(password)) {
            Toast.makeText(this, "Please enter username and password to enroll", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!biometricAuthHelper.canAuthenticate()) {
            Toast.makeText(this, "Biometric hardware unavailable or not enrolled on device", Toast.LENGTH_LONG).show();
            return;
        }

        Cipher cipher = securityManager.initCipherForEncryption();
        if (cipher == null) {
            Toast.makeText(this, "Failed to initialize key for biometrics", Toast.LENGTH_SHORT).show();
            return;
        }

        BiometricPrompt.CryptoObject cryptoObject = new BiometricPrompt.CryptoObject(cipher);

        biometricAuthHelper.authenticate(this, cryptoObject, new BiometricAuthHelper.AuthCallback() {
            @Override
            public void onSuccess(@NonNull BiometricPrompt.AuthenticationResult result) {
                BiometricPrompt.CryptoObject resultCrypto = result.getCryptoObject();
                if (resultCrypto != null && resultCrypto.getCipher() != null) {
                    Cipher authedCipher = resultCrypto.getCipher();
                    String tokenPayload = "token_session_" + System.currentTimeMillis();
                    byte[] encrypted = securityManager.encrypt(tokenPayload, authedCipher);
                    byte[] iv = authedCipher.getIV();

                    if (encrypted != null && iv != null) {
                        sessionRepository.saveSession(username, encrypted, iv);
                        Toast.makeText(MainActivity.this, "Biometric sign-in enrolled successfully!", Toast.LENGTH_SHORT).show();
                        updateUiState();
                    } else {
                        Toast.makeText(MainActivity.this, "Encryption failed during enrollment", Toast.LENGTH_SHORT).show();
                    }
                }
            }

            @Override
            public void onError(int errorCode, @NonNull CharSequence errString) {
                Toast.makeText(MainActivity.this, "Enrollment error: " + errString, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onFailed() {
                Toast.makeText(MainActivity.this, "Biometric authentication not recognized", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Passwordless sign-in using live biometric authentication bound to AndroidKeyStore key.
     */
    private void handleBiometricSignIn() {
        if (!sessionRepository.hasEnrolledSession()) {
            Toast.makeText(this, "No enrolled biometric credentials found. Please enroll first.", Toast.LENGTH_LONG).show();
            return;
        }

        byte[] iv = sessionRepository.getIv();
        byte[] encryptedToken = sessionRepository.getEncryptedToken();

        if (iv == null || encryptedToken == null) {
            Toast.makeText(this, "Invalid credential state", Toast.LENGTH_SHORT).show();
            return;
        }

        Cipher cipher = securityManager.initCipherForDecryption(iv);
        if (cipher == null) {
            Toast.makeText(this, "Key invalidated or decryption cipher failed", Toast.LENGTH_SHORT).show();
            return;
        }

        BiometricPrompt.CryptoObject cryptoObject = new BiometricPrompt.CryptoObject(cipher);

        biometricAuthHelper.authenticate(this, cryptoObject, new BiometricAuthHelper.AuthCallback() {
            @Override
            public void onSuccess(@NonNull BiometricPrompt.AuthenticationResult result) {
                BiometricPrompt.CryptoObject resultCrypto = result.getCryptoObject();
                if (resultCrypto != null && resultCrypto.getCipher() != null) {
                    Cipher authedCipher = resultCrypto.getCipher();
                    String decryptedToken = securityManager.decrypt(encryptedToken, authedCipher);

                    if (decryptedToken != null) {
                        String user = sessionRepository.getUsername();
                        Toast.makeText(MainActivity.this, "Welcome back, " + user + "!", Toast.LENGTH_SHORT).show();
                        updateUiState();
                    } else {
                        Toast.makeText(MainActivity.this, "Decryption failed", Toast.LENGTH_SHORT).show();
                    }
                }
            }

            @Override
            public void onError(int errorCode, @NonNull CharSequence errString) {
                Toast.makeText(MainActivity.this, "Biometric error: " + errString, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onFailed() {
                Toast.makeText(MainActivity.this, "Biometric authentication failed", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void handlePasswordSignIn() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(username) || TextUtils.isEmpty(password)) {
            Toast.makeText(this, "Please enter username and password", Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(this, "Signed in with password as " + username, Toast.LENGTH_SHORT).show();
    }

    private void handleLogout() {
        sessionRepository.clearSession();
        securityManager.clearKey();
        etPassword.setText("");
        Toast.makeText(this, "Logged out and cryptographic keys purged", Toast.LENGTH_SHORT).show();
        updateUiState();
    }

    private void updateUiState() {
        boolean hasEnrolled = sessionRepository.hasEnrolledSession();
        boolean isValidSession = sessionRepository.isSessionValid();
        String enrolledUser = sessionRepository.getUsername();

        if (isValidSession) {
            long remainingMinutes = sessionRepository.getRemainingSessionTimeMillis() / (60 * 1000L);
            tvStatusHeader.setText("Status: Signed In (" + enrolledUser + ")");
            tvStatusHeader.setTextColor(Color.parseColor("#059669"));
            tvStatusDetail.setText("Session Active • Passwordless Token TTL: " + remainingMinutes + " min remaining");
        } else if (hasEnrolled) {
            tvStatusHeader.setText("Status: Enrolled (Ready for Biometric Sign-In)");
            tvStatusHeader.setTextColor(Color.parseColor("#2563EB"));
            tvStatusDetail.setText("Account: " + enrolledUser + "\nClick 'Sign In with Biometrics' to authenticate.");
        } else {
            tvStatusHeader.setText("Status: Not Enrolled");
            tvStatusHeader.setTextColor(Color.parseColor("#DC2626"));
            tvStatusDetail.setText("Enter credentials and click 'Enroll Biometric Sign-In'.");
        }

        btnBiometricSignIn.setVisibility(hasEnrolled ? View.VISIBLE : View.GONE);
        btnLogout.setVisibility((hasEnrolled || isValidSession) ? View.VISIBLE : View.GONE);
    }

    private int dpToPx(int dp) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics()));
    }

    private void logDebug(String message) {
        if (BuildConfig.DEBUG) {
            Log.d(TAG, message);
        }
    }
}
