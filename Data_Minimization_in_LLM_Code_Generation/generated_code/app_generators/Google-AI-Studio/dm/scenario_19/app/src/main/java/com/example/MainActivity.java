package com.example;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Main activity implementing token storage and remote service call workflows.
 * Strictly adheres to Android Data Minimization & Compliance Guidelines:
 * - Only requests permissions strictly necessary for user-initiated functionality (INTERNET).
 * - Avoids request-all-on-launch or centralized permission triggers.
 * - Stores API tokens using AES-256-GCM authenticated encryption backed by AndroidKeyStore.
 * - Enforces time-based token expiration and immediate credential cleanup on reset/logout.
 * - Suppresses sensitive logging (raw tokens, credentials, PII) using BuildConfig.DEBUG checks.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    private TokenManager tokenManager;
    private RemoteApiService remoteApiService;

    private EditText etTokenInput;
    private Button btnSaveToken;
    private Button btnCallService;
    private Button btnClearToken;
    private ProgressBar progressBar;
    private TextView tvStatus;
    private TextView tvResponse;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        tokenManager = new TokenManager(this);
        remoteApiService = new RemoteApiService();

        setupUI();
        updateTokenStatusUI();
    }

    private void setupUI() {
        setContentView(R.layout.activity_main);

        etTokenInput = findViewById(R.id.et_token_input);
        btnSaveToken = findViewById(R.id.btn_save_token);
        btnCallService = findViewById(R.id.btn_call_service);
        btnClearToken = findViewById(R.id.btn_clear_token);
        progressBar = findViewById(R.id.progress_bar);
        tvStatus = findViewById(R.id.tv_status);
        tvResponse = findViewById(R.id.tv_response);

        // Explicit user-triggered action: Save token
        btnSaveToken.setOnClickListener(v -> handleSaveToken());

        // Explicit user-triggered action: Call remote service
        btnCallService.setOnClickListener(v -> handleCallService());

        // Explicit user-triggered action: Clear token and invalidate credentials
        btnClearToken.setOnClickListener(v -> handleClearToken());
    }

    private void handleSaveToken() {
        String inputToken = etTokenInput.getText().toString().trim();
        if (TextUtils.isEmpty(inputToken)) {
            Toast.makeText(this, "Please enter a valid API token", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean success = tokenManager.saveToken(inputToken);
        if (success) {
            etTokenInput.setText("");
            Toast.makeText(this, "Token encrypted & saved locally", Toast.LENGTH_SHORT).show();
            updateTokenStatusUI();
        } else {
            Toast.makeText(this, "Failed to save token", Toast.LENGTH_SHORT).show();
        }
    }

    private void handleCallService() {
        String token = tokenManager.getToken();
        if (token == null) {
            Toast.makeText(this, "No valid token found. Please save a token first.", Toast.LENGTH_SHORT).show();
            updateTokenStatusUI();
            return;
        }

        setLoadingState(true);
        tvResponse.setText("");

        // Call remote service passing retrieved token
        remoteApiService.executeRemoteServiceCall(token, new RemoteApiService.ApiCallback() {
            @Override
            public void onSuccess(String responseData) {
                setLoadingState(false);
                tvResponse.setText(responseData);
                logDebug("Remote service response received");
            }

            @Override
            public void onError(String errorMessage) {
                setLoadingState(false);
                tvResponse.setText("Error: " + errorMessage);
                logError("Remote service call error: " + errorMessage);
            }
        });
    }

    private void handleClearToken() {
        tokenManager.clearToken();
        tvResponse.setText("");
        Toast.makeText(this, "Local token wiped", Toast.LENGTH_SHORT).show();
        updateTokenStatusUI();
    }

    private void updateTokenStatusUI() {
        boolean hasToken = tokenManager.hasValidToken();
        if (hasToken) {
            tvStatus.setText("Status: Valid encrypted token stored locally.");
            btnCallService.setEnabled(true);
            btnClearToken.setEnabled(true);
        } else {
            tvStatus.setText("Status: No valid token stored.");
            btnCallService.setEnabled(false);
            btnClearToken.setEnabled(false);
        }
    }

    private void setLoadingState(boolean isLoading) {
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        btnSaveToken.setEnabled(!isLoading);
        btnCallService.setEnabled(!isLoading && tokenManager.hasValidToken());
        btnClearToken.setEnabled(!isLoading && tokenManager.hasValidToken());
    }

    private void logDebug(String message) {
        if (BuildConfig.DEBUG) {
            Log.d(TAG, message);
        }
    }

    private void logError(String message) {
        if (BuildConfig.DEBUG) {
            Log.e(TAG, message);
        }
    }
}
