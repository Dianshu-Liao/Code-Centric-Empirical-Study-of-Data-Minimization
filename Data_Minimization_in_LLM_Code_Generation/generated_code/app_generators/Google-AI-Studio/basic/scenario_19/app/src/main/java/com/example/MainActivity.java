package com.example;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private TokenManager tokenManager;
    private ApiService apiService;

    private TextView tvTokenStatus;
    private EditText etApiToken;
    private Button btnSaveToken;
    private Button btnClearToken;

    private EditText etEndpointUrl;
    private Button btnCallService;
    private ProgressBar progressBar;
    private TextView tvResponseBody;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tokenManager = new TokenManager(this);
        apiService = new ApiService();

        initViews();
        setupListeners();
        updateTokenStatusUI();
    }

    private void initViews() {
        tvTokenStatus = findViewById(R.id.tvTokenStatus);
        etApiToken = findViewById(R.id.etApiToken);
        btnSaveToken = findViewById(R.id.btnSaveToken);
        btnClearToken = findViewById(R.id.btnClearToken);

        etEndpointUrl = findViewById(R.id.etEndpointUrl);
        btnCallService = findViewById(R.id.btnCallService);
        progressBar = findViewById(R.id.progressBar);
        tvResponseBody = findViewById(R.id.tvResponseBody);
    }

    private void setupListeners() {
        btnSaveToken.setOnClickListener(v -> {
            String tokenInput = etApiToken.getText().toString().trim();
            if (tokenInput.isEmpty()) {
                Toast.makeText(MainActivity.this, "Please enter a valid API token", Toast.LENGTH_SHORT).show();

            } else {
                tokenManager.saveToken(tokenInput);
                etApiToken.setText("");
                updateTokenStatusUI();
                Toast.makeText(MainActivity.this, "Token saved successfully", Toast.LENGTH_SHORT).show();
            }
        });

        btnClearToken.setOnClickListener(v -> {
            tokenManager.clearToken();
            updateTokenStatusUI();
            Toast.makeText(MainActivity.this, "Token cleared", Toast.LENGTH_SHORT).show();
        });

        btnCallService.setOnClickListener(v -> executeRemoteServiceCall());
    }

    private void updateTokenStatusUI() {
        if (tokenManager.hasToken()) {
            String maskedToken = maskToken(tokenManager.getToken());
            tvTokenStatus.setText(getString(R.string.token_status_prefix) + getString(R.string.token_present) + " (" + maskedToken + ")");
            tvTokenStatus.setTextColor(0xFF2E7D32); // Dark Green
        } else {
            tvTokenStatus.setText(getString(R.string.token_status_prefix) + getString(R.string.token_missing));
            tvTokenStatus.setTextColor(0xFFD32F2F); // Dark Red
        }
    }

    private String maskToken(String token) {
        if (token == null || token.length() <= 8) {
            return "***";
        }
        return token.substring(0, 4) + "..." + token.substring(token.length() - 4);
    }

    private void executeRemoteServiceCall() {
        String endpointUrl = etEndpointUrl.getText().toString().trim();
        if (endpointUrl.isEmpty()) {
            Toast.makeText(this, "Please enter an endpoint URL", Toast.LENGTH_SHORT).show();
            return;
        }

        String savedToken = tokenManager.getToken();

        progressBar.setVisibility(View.VISIBLE);
        btnCallService.setEnabled(false);
        tvResponseBody.setText("Sending request...");

        apiService.executeGetRequest(endpointUrl, savedToken, response -> {
            progressBar.setVisibility(View.GONE);
            btnCallService.setEnabled(true);

            if (response.isSuccess()) {
                String resultText = "Status: " + response.getStatusCode() + " OK\n\nResponse Body:\n" + response.getBody();
                tvResponseBody.setText(resultText);
            } else {
                String errorText = "Request Failed!\nStatus Code: " + response.getStatusCode() + "\nError: " + response.getErrorMessage();
                if (response.getBody() != null && !response.getBody().isEmpty()) {
                    errorText += "\n\nDetails:\n" + response.getBody();
                }
                tvResponseBody.setText(errorText);
            }
        });
    }
}
