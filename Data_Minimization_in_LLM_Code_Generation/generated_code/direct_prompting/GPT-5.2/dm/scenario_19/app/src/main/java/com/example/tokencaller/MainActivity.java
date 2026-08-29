package com.example.tokencaller;

import android.os.Bundle;
import android.text.method.PasswordTransformationMethod;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private EditText tokenInput;
    private TextView statusText;

    private final ExecutorService io = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tokenInput = findViewById(R.id.tokenInput);
        statusText = findViewById(R.id.statusText);

        // Treat token as sensitive input.
        tokenInput.setTransformationMethod(PasswordTransformationMethod.getInstance());

        Button saveBtn = findViewById(R.id.saveTokenBtn);
        Button callBtn = findViewById(R.id.callApiBtn);
        Button clearBtn = findViewById(R.id.clearTokenBtn);

        // Load existing token (if any) without logging it.
        io.execute(() -> {
            final String token = TokenStore.getValidTokenOrNull(this);
            runOnUiThread(() -> {
                if (token != null) {
                    statusText.setText(getString(R.string.token_present));
                } else {
                    statusText.setText(getString(R.string.token_missing));
                }
            });
        });

        saveBtn.setOnClickListener(v -> onSaveTokenClicked());
        callBtn.setOnClickListener(v -> onCallApiClicked());
        clearBtn.setOnClickListener(v -> onClearTokenClicked());
    }

    private void onSaveTokenClicked() {
        final String token = tokenInput.getText() != null ? tokenInput.getText().toString().trim() : "";
        if (token.isEmpty()) {
            statusText.setText(getString(R.string.enter_token));
            return;
        }

        // User-initiated action: store token with expiry.
        io.execute(() -> {
            TokenStore.saveToken(this, token);
            runOnUiThread(() -> {
                tokenInput.setText("");
                statusText.setText(getString(R.string.token_saved));
            });
        });
    }

    private void onCallApiClicked() {
        // User-initiated action: call remote service using stored token.
        statusText.setText(getString(R.string.calling));

        io.execute(() -> {
            String token = TokenStore.getValidTokenOrNull(this);
            if (token == null) {
                runOnUiThread(() -> statusText.setText(getString(R.string.token_missing_or_expired)));
                return;
            }

            ApiClient.ApiResult result = ApiClient.callProtectedEndpoint(token);

            runOnUiThread(() -> {
                if (result.success) {
                    statusText.setText(getString(R.string.call_success, result.httpCode, result.bodySnippet));
                } else {
                    statusText.setText(getString(R.string.call_failed, result.httpCode, result.errorMessage));
                }
            });
        });
    }

    private void onClearTokenClicked() {
        // User-initiated action: clear token and delete key material.
        io.execute(() -> {
            TokenStore.clear(this);
            runOnUiThread(() -> statusText.setText(getString(R.string.token_cleared)));
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        io.shutdown();
    }

    @NonNull
    @Override
    public String toString() {
        // Avoid accidental logging of sensitive UI state.
        return "MainActivity";
    }
}
