package com.example.tokenapp;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.security.GeneralSecurityException;

public class MainActivity extends AppCompatActivity {

    private EditText etToken;
    private EditText etEndpoint;
    private EditText etRequestBody;
    private Button btnSave;
    private Button btnClear;
    private Button btnGet;
    private Button btnPost;
    private TextView tvResponse;
    private ProgressBar progressBar;
    private ScrollView scrollResponse;

    private TokenManager tokenManager;
    private ApiService apiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bindViews();
        initTokenManager();
        setupListeners();
        loadExistingToken();
    }

    private void bindViews() {
        etToken = findViewById(R.id.et_token);
        etEndpoint = findViewById(R.id.et_endpoint);
        etRequestBody = findViewById(R.id.et_request_body);
        btnSave = findViewById(R.id.btn_save);
        btnClear = findViewById(R.id.btn_clear);
        btnGet = findViewById(R.id.btn_get);
        btnPost = findViewById(R.id.btn_post);
        tvResponse = findViewById(R.id.tv_response);
        progressBar = findViewById(R.id.progress_bar);
        scrollResponse = findViewById(R.id.scroll_response);
    }

    private void initTokenManager() {
        try {
            tokenManager = new TokenManager(this);
            apiService = new ApiService(tokenManager);
        } catch (GeneralSecurityException | java.io.IOException e) {
            Toast.makeText(this, "Failed to initialize secure storage: " + e.getMessage(), Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private void setupListeners() {
        btnSave.setOnClickListener(v -> {
            String token = etToken.getText().toString().trim();
            if (token.isEmpty()) {
                etToken.setError("Token cannot be empty");
                return;
            }
            tokenManager.saveToken(token);
            Toast.makeText(this, "Token saved securely", Toast.LENGTH_SHORT).show();
        });

        btnClear.setOnClickListener(v -> {
            tokenManager.clearToken();
            etToken.setText("");
            Toast.makeText(this, "Token cleared", Toast.LENGTH_SHORT).show();
        });

        btnGet.setOnClickListener(v -> {
            String endpoint = etEndpoint.getText().toString().trim();
            if (endpoint.isEmpty()) {
                etEndpoint.setError("Endpoint URL is required");
                return;
            }
            setLoading(true);
            apiService.get(endpoint, new ApiService.Callback() {
                @Override
                public void onSuccess(int statusCode, String responseBody) {
                    setLoading(false);
                    displayResponse("GET  |  " + statusCode + "\n\n" + responseBody);
                }

                @Override
                public void onError(String errorMessage) {
                    setLoading(false);
                    displayResponse("ERROR\n\n" + errorMessage);
                }
            });
        });

        btnPost.setOnClickListener(v -> {
            String endpoint = etEndpoint.getText().toString().trim();
            if (endpoint.isEmpty()) {
                etEndpoint.setError("Endpoint URL is required");
                return;
            }
            String body = etRequestBody.getText().toString().trim();
            setLoading(true);
            apiService.post(endpoint, body, new ApiService.Callback() {
                @Override
                public void onSuccess(int statusCode, String responseBody) {
                    setLoading(false);
                    displayResponse("POST  |  " + statusCode + "\n\n" + responseBody);
                }

                @Override
                public void onError(String errorMessage) {
                    setLoading(false);
                    displayResponse("ERROR\n\n" + errorMessage);
                }
            });
        });
    }

    private void loadExistingToken() {
        String existing = tokenManager.getToken();
        if (existing != null && !existing.isEmpty()) {
            etToken.setText(existing);
        }
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnGet.setEnabled(!loading);
        btnPost.setEnabled(!loading);
    }

    private void displayResponse(String text) {
        tvResponse.setText(text);
        scrollResponse.post(() -> scrollResponse.fullScroll(View.FOCUS_DOWN));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (apiService != null) {
            apiService.shutdown();
        }
    }
}
