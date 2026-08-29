package com.example.scenario19;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "Scenario19";

    private EditText tokenInput;
    private EditText endpointInput;
    private TextView outputText;

    private TokenStore tokenStore;
    private ApiService apiService;
    private ExecutorService ioExecutor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tokenStore = new TokenStore(this);
        apiService = new ApiService();
        ioExecutor = Executors.newSingleThreadExecutor();

        tokenStore.clearExpiredOrInvalidData();
        bindViews();
        bindActions();
        updateTokenStatus();
    }

    @Override
    protected void onDestroy() {
        if (ioExecutor != null) {
            ioExecutor.shutdownNow();
        }
        super.onDestroy();
    }

    private void bindViews() {
        tokenInput = findViewById(R.id.editToken);
        endpointInput = findViewById(R.id.editEndpoint);
        outputText = findViewById(R.id.textOutput);
    }

    private void bindActions() {
        Button saveTokenButton = findViewById(R.id.btnSaveToken);
        Button callApiButton = findViewById(R.id.btnCallApi);
        Button clearTokenButton = findViewById(R.id.btnClearToken);

        saveTokenButton.setOnClickListener(v -> saveToken());
        callApiButton.setOnClickListener(v -> callApi());
        clearTokenButton.setOnClickListener(v -> clearToken());
    }

    private void saveToken() {
        String token = tokenInput.getText().toString().trim();
        if (TextUtils.isEmpty(token)) {
            outputText.setText("Token is required.");
            return;
        }

        try {
            // Short retention window for data minimization.
            tokenStore.saveToken(token, TokenStore.daysToMillis(1));
            tokenInput.setText("");
            outputText.setText("Token saved securely.");
            updateTokenStatus();
        } catch (GeneralSecurityException e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Token save failed", e);
            }
            outputText.setText("Failed to save token.");
        }
    }

    private void callApi() {
        String endpoint = endpointInput.getText().toString().trim();
        if (TextUtils.isEmpty(endpoint)) {
            outputText.setText("Endpoint URL is required.");
            return;
        }

        ioExecutor.execute(() -> {
            try {
                String token = tokenStore.getValidToken();
                if (TextUtils.isEmpty(token)) {
                    runOnUiThread(() -> outputText.setText("No valid token. Save token first."));
                    return;
                }

                String result = apiService.callService(endpoint, token);
                runOnUiThread(() -> outputText.setText(result));
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "API call completed with token " + TokenStore.masked(token));
                }
            } catch (GeneralSecurityException e) {
                runOnUiThread(() -> outputText.setText("Token is invalid or expired."));
                if (BuildConfig.DEBUG) {
                    Log.e(TAG, "Token decrypt failed", e);
                }
            } catch (IOException e) {
                runOnUiThread(() -> outputText.setText("Network call failed: " + e.getMessage()));
                if (BuildConfig.DEBUG) {
                    Log.e(TAG, "API call failed", e);
                }
            }
        });
    }

    private void clearToken() {
        tokenStore.clearToken();
        outputText.setText("Token cleared.");
        updateTokenStatus();
    }

    private void updateTokenStatus() {
        boolean valid = tokenStore.hasValidToken();
        String text = valid ? "Token status: available" : "Token status: not set";
        outputText.setText(text);
    }
}
