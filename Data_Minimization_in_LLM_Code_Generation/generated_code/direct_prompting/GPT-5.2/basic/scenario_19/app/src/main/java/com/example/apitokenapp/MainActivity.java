package com.example.apitokenapp;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private EditText tokenInput;
    private Button saveTokenButton;
    private Button callApiButton;
    private Button clearTokenButton;
    private ProgressBar progress;
    private TextView statusText;

    private TokenStore tokenStore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tokenStore = new TokenStore(this);

        tokenInput = findViewById(R.id.tokenInput);
        saveTokenButton = findViewById(R.id.saveTokenButton);
        callApiButton = findViewById(R.id.callApiButton);
        clearTokenButton = findViewById(R.id.clearTokenButton);
        progress = findViewById(R.id.progress);
        statusText = findViewById(R.id.statusText);

        String existing = tokenStore.getToken();
        if (!TextUtils.isEmpty(existing)) {
            tokenInput.setText(existing);
            statusText.setText("Token loaded from storage.");
        } else {
            statusText.setText("No token saved yet.");
        }

        saveTokenButton.setOnClickListener(v -> {
            String token = tokenInput.getText().toString().trim();
            if (TextUtils.isEmpty(token)) {
                statusText.setText("Enter a token to save.");
                return;
            }
            tokenStore.saveToken(token);
            statusText.setText("Token saved locally.");
        });

        clearTokenButton.setOnClickListener(v -> {
            tokenStore.clearToken();
            tokenInput.setText("");
            statusText.setText("Token cleared.");
        });

        callApiButton.setOnClickListener(v -> {
            String token = tokenStore.getToken();
            if (TextUtils.isEmpty(token)) {
                statusText.setText("Save a token first.");
                return;
            }

            setLoading(true);
            statusText.setText("Calling remote service...");

            ApiClient.callProtectedEndpoint(token, new ApiClient.Callback() {
                @Override
                public void onSuccess(int httpCode, String body) {
                    runOnUiThread(() -> {
                        setLoading(false);
                        statusText.setText("Success (" + httpCode + "):\n" + body);
                    });
                }

                @Override
                public void onError(String message, Exception e) {
                    runOnUiThread(() -> {
                        setLoading(false);
                        statusText.setText("Error:\n" + message);
                    });
                }
            });
        });
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        callApiButton.setEnabled(!loading);
        saveTokenButton.setEnabled(!loading);
        clearTokenButton.setEnabled(!loading);
    }
}
