package com.secureapi.app;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.chip.Chip;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textview.MaterialTextView;

/**
 * Main (and only) screen.
 *
 * Every permission-sensitive or network operation is triggered
 * by an explicit user action — there are no automatic requests
 * in lifecycle callbacks.
 */
public final class MainActivity extends AppCompatActivity {

    private TokenManager tokenManager;
    private ApiService apiService;

    // Views
    private TextInputEditText tokenInput;
    private TextInputEditText endpointInput;
    private MaterialTextView tokenStatusLabel;
    private MaterialTextView responseText;
    private Chip statusChip;
    private LinearProgressIndicator progressBar;
    private View saveTokenButton;
    private View clearTokenButton;
    private View callApiButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tokenManager = TokenManager.getInstance();
        apiService = new ApiService(tokenManager);

        bindViews();
        refreshTokenStatus();

        // ---- User-triggered actions ONLY — no automatic requests ----

        saveTokenButton.setOnClickListener(v -> onSaveTokenClicked());
        clearTokenButton.setOnClickListener(v -> onClearTokenClicked());
        callApiButton.setOnClickListener(v -> onCallApiClicked());

        // Handle IME "Done" action on the endpoint field
        endpointInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO) {
                onCallApiClicked();
                return true;
            }
            return false;
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (apiService != null) {
            apiService.shutdown();
        }
    }

    // ---- view bindings ----

    private void bindViews() {
        tokenInput = findViewById(R.id.tokenInput);
        endpointInput = findViewById(R.id.endpointInput);
        tokenStatusLabel = findViewById(R.id.tokenStatusLabel);
        responseText = findViewById(R.id.responseText);
        statusChip = findViewById(R.id.statusChip);
        progressBar = findViewById(R.id.progressBar);
        saveTokenButton = findViewById(R.id.saveTokenButton);
        clearTokenButton = findViewById(R.id.clearTokenButton);
        callApiButton = findViewById(R.id.callApiButton);
    }

    // ---- token management (user-initiated) ----

    private void onSaveTokenClicked() {
        String token = tokenInput.getText().toString().trim();
        if (TextUtils.isEmpty(token)) {
            tokenInput.setError("Token cannot be empty.");
            return;
        }
        tokenInput.setError(null);

        tokenManager.saveToken(token);
        tokenInput.setText("");               // Clear the field — don't keep raw token in UI
        refreshTokenStatus();
        Toast.makeText(this, R.string.token_saved, Toast.LENGTH_SHORT).show();
    }

    private void onClearTokenClicked() {
        tokenManager.clearToken();
        tokenManager.invalidateKeys();
        tokenInput.setText("");
        refreshTokenStatus();
        responseText.setText("");
        statusChip.setText(R.string.status);
        Toast.makeText(this, R.string.token_cleared, Toast.LENGTH_SHORT).show();
    }

    private void refreshTokenStatus() {
        if (tokenManager.hasToken()) {
            tokenStatusLabel.setText("Token is stored (encrypted, AndroidKeyStore).");
            tokenStatusLabel.setTextColor(getColor(android.R.color.holo_green_dark));
        } else {
            tokenStatusLabel.setText("No token stored.");
            tokenStatusLabel.setTextColor(
                    getColor(com.google.android.material.R.color.material_on_surface_emphasis_medium));
        }
    }

    // ---- API call (user-initiated) ----

    private void onCallApiClicked() {
        String endpoint = endpointInput.getText().toString().trim();
        if (TextUtils.isEmpty(endpoint)) {
            endpointInput.setError("Endpoint URL is required.");
            return;
        }
        endpointInput.setError(null);

        setLoading(true);
        statusChip.setText("…");

        apiService.callGetEndpoint(endpoint, result -> {
            // Post UI updates back to the main thread
            runOnUiThread(() -> {
                setLoading(false);
                displayResult(result);
            });
        });
    }

    private void displayResult(@NonNull ApiRepository.Result result) {
        if (result.errorMessage != null && result.statusCode <= 0) {
            // Network / client-side error
            statusChip.setText("ERR");
            statusChip.setChipBackgroundColorResource(android.R.color.holo_red_dark);
            responseText.setText(result.errorMessage);
            return;
        }

        statusChip.setText(String.valueOf(result.statusCode));
        if (result.isSuccess()) {
            statusChip.setChipBackgroundColorResource(android.R.color.holo_green_dark);
        } else {
            statusChip.setChipBackgroundColorResource(android.R.color.holo_orange_dark);
        }

        // Display the body — but never log it to the system log
        if (result.body != null && !result.body.isEmpty()) {
            responseText.setText(result.body);
        } else {
            responseText.setText("(empty response body)");
        }
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        callApiButton.setEnabled(!loading);
    }
}
