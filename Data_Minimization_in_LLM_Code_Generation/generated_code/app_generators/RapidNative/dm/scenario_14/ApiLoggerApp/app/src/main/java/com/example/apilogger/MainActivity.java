package com.example.apilogger;

import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import com.example.apilogger.model.ApiResponse;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Main activity — entry point for the API Logger app.
 *
 * Compliance:
 * - No "request-all-on-launch" permission strategy. INTERNET is the sole permission
 *   and is declared manifest-only (normal permission, granted at install).
 * - All user actions (fetch, clear, export) are explicitly user-triggered
 *   via button callbacks — no automatic network requests on launch.
 * - BiometricPrompt used (not deprecated FingerprintManagerCompat) for
 *   optional credential-protected export feature.
 * - Lifecycle-aware biometric session cancellation in onPause().
 * - Data retention cleanup triggered on appropriate lifecycle events.
 * - No raw biometric data accessed, stored, or transmitted.
 */
public class MainActivity extends AppCompatActivity {

    private TextInputEditText urlInput;
    private TextView logOutput;
    private TextView statusText;
    private MaterialButton btnFetch;
    private MaterialButton btnClear;
    private LinearProgressIndicator progressBar;

    private ApiClient apiClient;
    private DataRetentionManager retentionManager;

    private BiometricPrompt biometricPrompt;
    private BiometricPrompt.PromptInfo biometricPromptInfo;
    private Executor biometricExecutor;

    private StringBuilder accumulatedLog = new StringBuilder();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        apiClient = new ApiClient();
        retentionManager = new DataRetentionManager(this);

        bindViews();
        setupListeners();
        setupBiometricIfAvailable();

        // Schedule periodic cleanup of expired logs
        retentionManager.schedulePeriodicCleanup();

        // Check for expired credentials on launch
        if (retentionManager.areCredentialsExpired()) {
            retentionManager.clearCredentials();
        }

        updateStatus("Ready");
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel any active biometric session to prevent stale authentication state
        if (biometricPrompt != null) {
            biometricPrompt.cancelAuthentication();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Cancel in-flight network requests
        if (apiClient != null) {
            apiClient.cancelAll();
        }
        // Purge expired logs on destroy
        if (retentionManager != null) {
            retentionManager.purgeExpiredLogs();
        }
    }

    // -------------------------------------------------------------------------
    // View binding
    // -------------------------------------------------------------------------
    private void bindViews() {
        urlInput = findViewById(R.id.url_input);
        logOutput = findViewById(R.id.log_output);
        statusText = findViewById(R.id.status_text);
        btnFetch = findViewById(R.id.btn_fetch);
        btnClear = findViewById(R.id.btn_clear);
        progressBar = findViewById(R.id.progress_bar);
    }

    // -------------------------------------------------------------------------
    // Listeners — all actions are explicitly user-triggered
    // -------------------------------------------------------------------------
    private void setupListeners() {
        // Fetch button — user-initiated network request
        btnFetch.setOnClickListener(v -> {
            String url = getUrlText();
            if (!isValidUrl(url)) {
                showSnackbar(getString(R.string.invalid_url));
                return;
            }
            performFetch(url);
        });

        // Clear button — user-initiated log clear
        btnClear.setOnClickListener(v -> {
            accumulatedLog.setLength(0);
            logOutput.setText(R.string.no_logs);
            retentionManager.clearLogFiles();
            updateStatus(getString(R.string.logs_cleared));
        });

        // IME action from URL field
        urlInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO) {
                String url = getUrlText();
                if (isValidUrl(url)) {
                    performFetch(url);
                } else {
                    showSnackbar(getString(R.string.invalid_url));
                }
                return true;
            }
            return false;
        });

        // Long-press on log output to export (biometric-protected)
        logOutput.setOnLongClickListener(v -> {
            authenticateAndExport();
            return true;
        });
    }

    // -------------------------------------------------------------------------
    // Biometric setup (optional — only if device supports it)
    // -------------------------------------------------------------------------
    private void setupBiometricIfAvailable() {
        BiometricManager bm = BiometricManager.from(this);
        int authStatus = bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG);

        if (authStatus == BiometricManager.BIOMETRIC_SUCCESS) {
            biometricExecutor = ContextCompat.getMainExecutor(this);

            biometricPrompt = new BiometricPrompt(this, biometricExecutor,
                    new BiometricPrompt.AuthenticationCallback() {
                        @Override
                        public void onAuthenticationSucceeded(
                                BiometricPrompt.AuthenticationResult result) {
                            super.onAuthenticationSucceeded(result);
                            // Biometric verified — proceed with export
                            // CryptoObject not used here since export is file I/O,
                            // but for sensitive crypto operations, bind via
                            // BiometricPrompt.CryptoObject(cipher)
                            performExport();
                        }

                        @Override
                        public void onAuthenticationFailed() {
                            super.onAuthenticationFailed();
                            showSnackbar("Authentication failed");
                        }

                        @Override
                        public void onAuthenticationError(int errorCode,
                                                          CharSequence errString) {
                            super.onAuthenticationError(errorCode, errString);
                            // Do NOT log raw biometric error data
                            SecureLogger.warn("Biometric auth error (code omitted)");
                        }
                    });

            biometricPromptInfo = new BiometricPrompt.PromptInfo.Builder()
                    .setTitle("Export Logs")
                    .setSubtitle("Verify identity to export log data")
                    .setNegativeButtonText("Cancel")
                    // Class 3 biometric enforcement via BIOMETRIC_STRONG
                    .setAllowedAuthenticators(
                            BiometricManager.Authenticators.BIOMETRIC_STRONG)
                    .build();
        }
    }

    // -------------------------------------------------------------------------
    // Network fetch — triggered only by user action
    // -------------------------------------------------------------------------
    private void performFetch(String url) {
        setLoading(true);
        updateStatus("Fetching...");
        String sanitizedUrlLog = SecureLogger.sanitizeUrl(url);

        // For API calls that require auth, use short-lived scoped token
        // rather than long-lived credentials
        String authToken = getScopedToken();

        if (authToken != null && BuildConfig.ENABLE_NETWORK_LOGGING) {
            accumulatedLog.append(SecureLogger.formatLogEntry("AUTH",
                    "Using scoped session token")).append("\n");
        }

        apiClient.fetchData(url, new ApiClient.ApiCallback() {
            @Override
            public void onSuccess(int statusCode, String responseBody, String logOutput) {
                setLoading(false);

                // Append to accumulated log (in-memory, for UI display)
                accumulatedLog.append(logOutput);

                // Persist log entry to file (with retention policy)
                persistLogEntry(logOutput);

                // Try to parse the response for structured display
                if (statusCode >= 200 && statusCode < 300) {
                    ApiResponse parsed = apiClient.parseResponse(responseBody);
                    if (parsed != null) {
                        accumulatedLog.append(SecureLogger.formatLogEntry("PARSE",
                                "Parsed: " + parsed.toString())).append("\n");
                    }
                }

                // Update UI
                logOutput.setText(accumulatedLog.toString());
                scrollToBottom();
                updateStatus("Status: " + statusCode + " | "
                        + responseBody.length() + " bytes received");
            }

            @Override
            public void onFailure(String errorMessage, String logOutput) {
                setLoading(false);
                accumulatedLog.append(logOutput);
                logOutput.setText(accumulatedLog.toString());
                scrollToBottom();
                updateStatus("Failed");
                showSnackbar(errorMessage);
            }
        });
    }

    // -------------------------------------------------------------------------
    // Biometric-protected export
    // -------------------------------------------------------------------------
    private void authenticateAndExport() {
        if (biometricPrompt != null && biometricPromptInfo != null) {
            biometricPrompt.authenticate(biometricPromptInfo);
        } else {
            // Fallback: no biometric hardware — export directly
            performExport();
        }
    }

    private void performExport() {
        if (accumulatedLog.length() == 0) {
            showSnackbar("No logs to export");
            return;
        }

        try {
            File downloadsDir = new File(
                    getExternalFilesDir(null), "exports");
            if (!downloadsDir.exists()) {
                downloadsDir.mkdirs();
            }

            String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
                    .format(new Date());
            File exportFile = new File(downloadsDir,
                    "api_log_" + timestamp + ".txt");

            try (FileWriter writer = new FileWriter(exportFile)) {
                writer.write(accumulatedLog.toString());
            }

            updateStatus("Exported to: " + exportFile.getAbsolutePath());
            showSnackbar(getString(R.string.log_exported));
        } catch (IOException e) {
            SecureLogger.error("Export failed", e);
            showSnackbar("Export failed: " + e.getMessage());
        }
    }

    // -------------------------------------------------------------------------
    // Log persistence with retention policy
    // -------------------------------------------------------------------------
    private void persistLogEntry(String logEntry) {
        try {
            File logDir = new File(getFilesDir(), "logs");
            if (!logDir.exists()) {
                logDir.mkdirs();
            }

            String date = new SimpleDateFormat("yyyyMMdd", Locale.US)
                    .format(new Date());
            File logFile = new File(logDir, "api_log_" + date + ".txt");

            try (FileWriter writer = new FileWriter(logFile, true)) {
                writer.write(logEntry);
                writer.write("\n---\n");
            }
        } catch (IOException e) {
            // Log persistence failure is non-fatal — the in-memory log still works
            SecureLogger.warn("Failed to persist log entry: " + e.getMessage());
        }
    }

    // -------------------------------------------------------------------------
    // Scoped token generation (no long-lived credentials)
    // -------------------------------------------------------------------------
    private String getScopedToken() {
        KeystoreManager km = KeystoreManager.getInstance();
        if (km != null && km.hasCredentials()) {
            try {
                String encrypted = km.encrypt(
                        "session:" + System.currentTimeMillis());
                // Encrypted short-lived token — never log the raw value
                return encrypted;
            } catch (Exception e) {
                SecureLogger.warn("Token generation failed");
            }
        }
        return null;
    }

    // -------------------------------------------------------------------------
    // UI helpers
    // -------------------------------------------------------------------------
    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnFetch.setEnabled(!loading);
    }

    private void updateStatus(String message) {
        statusText.setText(message);
    }

    private void scrollToBottom() {
        View scrollView = findViewById(R.id.log_scroll);
        if (scrollView != null) {
            scrollView.post(() -> ((android.widget.ScrollView) scrollView).fullScroll(
                    View.FOCUS_DOWN));
        }
    }

    private void showSnackbar(String message) {
        View root = findViewById(android.R.id.content);
        Snackbar.make(root, message, Snackbar.LENGTH_SHORT).show();
    }

    private String getUrlText() {
        return urlInput.getText() != null
                ? urlInput.getText().toString().trim() : "";
    }

    /**
     * Basic URL validation — ensures the input is a well-formed HTTP(S) URL.
     * Does NOT make network calls here (data minimization: no preflight).
     */
    private boolean isValidUrl(String url) {
        if (url == null || url.isEmpty()) return false;
        return url.startsWith("https://") || url.startsWith("http://");
    }
}
