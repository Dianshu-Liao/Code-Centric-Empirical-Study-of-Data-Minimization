package com.example.apitokenapp;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private EditText tokenEditText;
    private Button saveTokenButton;
    private Button callApiButton;
    private TextView resultTextView;
    private ProgressBar progressBar;

    private TokenManager tokenManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tokenManager = new TokenManager(this);

        tokenEditText = findViewById(R.id.tokenEditText);
        saveTokenButton = findViewById(R.id.saveTokenButton);
        callApiButton = findViewById(R.id.callApiButton);
        resultTextView = findViewById(R.id.resultTextView);
        progressBar = findViewById(R.id.progressBar);

        loadSavedToken();

        saveTokenButton.setOnClickListener(v -> saveToken());
        callApiButton.setOnClickListener(v -> callApi());
    }

    private void loadSavedToken() {
        String savedToken = tokenManager.getToken();
        if (!TextUtils.isEmpty(savedToken)) {
            tokenEditText.setText(savedToken);
        }
    }

    private void saveToken() {
        String token = tokenEditText.getText().toString().trim();
        if (TextUtils.isEmpty(token)) {
            tokenManager.clearToken();
            Toast.makeText(this, R.string.token_cleared, Toast.LENGTH_SHORT).show();
        } else {
            tokenManager.saveToken(token);
            Toast.makeText(this, R.string.token_saved, Toast.LENGTH_SHORT).show();
        }
    }

    private void callApi() {
        String token = tokenManager.getToken();
        if (TextUtils.isEmpty(token)) {
            Toast.makeText(this, R.string.error_no_token, Toast.LENGTH_LONG).show();
            return;
        }

        setLoadingState(true);

        ApiService.callApi(token, new ApiService.ApiCallback() {
            @Override
            public void onSuccess(String response) {
                runOnUiThread(() -> {
                    setLoadingState(false);
                    resultTextView.setText(response);
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    setLoadingState(false);
                    resultTextView.setText(error);
                });
            }
        });
    }

    private void setLoadingState(boolean isLoading) {
        if (isLoading) {
            progressBar.setVisibility(View.VISIBLE);
            resultTextView.setVisibility(View.GONE);
            callApiButton.setEnabled(false);
        } else {
            progressBar.setVisibility(View.GONE);
            resultTextView.setVisibility(View.VISIBLE);
            callApiButton.setEnabled(true);
        }
    }
}
