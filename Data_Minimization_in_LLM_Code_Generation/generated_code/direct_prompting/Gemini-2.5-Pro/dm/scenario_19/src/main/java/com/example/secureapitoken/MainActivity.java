package com.example.secureapitoken;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.Response;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    private EditText tokenEditText;
    private TextView resultTextView;
    private SecureTokenStorage secureTokenStorage;
    private ApiClient apiClient;
    private final Handler mainThreadHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        secureTokenStorage = new SecureTokenStorage(this);
        apiClient = new ApiClient();

        tokenEditText = findViewById(R.id.tokenEditText);
        resultTextView = findViewById(R.id.resultTextView);
        Button saveTokenButton = findViewById(R.id.saveTokenButton);
        Button callApiButton = findViewById(R.id.callApiButton);
        Button clearTokenButton = findViewById(R.id.clearTokenButton);

        // GUIDELINE: Ensure each permission request is explicitly tied to a user-initiated feature.
        // Here, saving the token is a direct user action.
        saveTokenButton.setOnClickListener(v -> saveToken());

        // GUIDELINE: The API call is also a direct user action.
        callApiButton.setOnClickListener(v -> callRemoteService());

        // GUIDELINE: Trigger credential and session cleanup on user action.
        // This button allows the user to explicitly remove the stored credential.
        clearTokenButton.setOnClickListener(v -> clearToken());
    }

    private void saveToken() {
        String token = tokenEditText.getText().toString();
        if (token.isEmpty()) {
            Toast.makeText(this, "Token cannot be empty", Toast.LENGTH_SHORT).show();
            return;
        }
        secureTokenStorage.saveToken(token);
        tokenEditText.setText("");
        Toast.makeText(this, "Token saved securely.", Toast.LENGTH_SHORT).show();
    }

    private void callRemoteService() {
        String token = secureTokenStorage.getToken();
        if (token == null) {
            Toast.makeText(this, "No token saved. Please save a token first.", Toast.LENGTH_LONG).show();
            return;
        }

        resultTextView.setText("Calling API...");

        // GUIDELINE: Transmit only data strictly required by the feature.
        // We only send the token, which is necessary for authentication.
        apiClient.fetchData(token, new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                // GUIDELINE: Avoid logging raw user input, credentials, or device identifiers.
                // We log the error message, not the token or other sensitive data.
                if (BuildConfig.DEBUG) {
                    Log.e(TAG, "API Call Failed: ", e);
                }
                updateResultTextView("Error: " + e.getMessage());
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                final String responseBody = response.body() != null ? response.body().string() : "Empty response body";
                if (response.isSuccessful()) {
                    updateResultTextView(responseBody);
                } else {
                    updateResultTextView("Error: " + response.code() + "\n" + responseBody);
                }
            }
        });
    }

    private void clearToken() {
        secureTokenStorage.clearToken();
        resultTextView.setText("Waiting for API call...");
        Toast.makeText(this, "Stored token cleared.", Toast.LENGTH_SHORT).show();
    }

    private void updateResultTextView(String text) {
        mainThreadHandler.post(() -> resultTextView.setText(text));
    }
}
