package com.example.scenario29;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.security.GeneralSecurityException;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private static final long DEFAULT_TTL_SECONDS = 120L;

    private EditText flowIdInput;
    private EditText codeInput;
    private EditText ttlInput;
    private TextView resultText;
    private VerificationCodeStore store;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        flowIdInput = findViewById(R.id.flowIdInput);
        codeInput = findViewById(R.id.codeInput);
        ttlInput = findViewById(R.id.ttlInput);
        resultText = findViewById(R.id.resultText);
        Button saveButton = findViewById(R.id.saveButton);
        Button consumeButton = findViewById(R.id.consumeButton);
        Button cleanupButton = findViewById(R.id.cleanupButton);

        store = new VerificationCodeStore(this);

        saveButton.setOnClickListener(v -> handleSave());
        consumeButton.setOnClickListener(v -> handleConsume());
        cleanupButton.setOnClickListener(v -> handleCleanup());
    }

    private void handleSave() {
        String flowId = trimOrEmpty(flowIdInput.getText().toString());
        String code = trimOrEmpty(codeInput.getText().toString());

        if (TextUtils.isEmpty(flowId) || TextUtils.isEmpty(code)) {
            resultText.setText("flowId and code are required.");
            return;
        }

        long ttlSeconds = parseTtlSeconds(ttlInput.getText().toString());
        long ttlMillis = ttlSeconds * 1000L;

        try {
            long rowId = store.saveCode(flowId, code, ttlMillis);
            codeInput.setText("");
            resultText.setText(String.format(
                    Locale.US,
                    "Saved one-time code for flowId=%s (rowId=%d, ttl=%ds).",
                    flowId,
                    rowId,
                    ttlSeconds
            ));
        } catch (GeneralSecurityException e) {
            resultText.setText("Failed to save code securely.");
        }
    }

    private void handleConsume() {
        String flowId = trimOrEmpty(flowIdInput.getText().toString());
        if (TextUtils.isEmpty(flowId)) {
            resultText.setText("flowId is required.");
            return;
        }

        try {
            VerificationCode consumed = store.consumeCode(flowId);
            if (consumed == null) {
                resultText.setText(String.format(
                        Locale.US,
                        "No active one-time code found for flowId=%s.",
                        flowId
                ));
                return;
            }
            resultText.setText(String.format(
                    Locale.US,
                    "Consumed code for flowId=%s: %s",
                    consumed.getFlowId(),
                    consumed.getCode()
            ));
        } catch (GeneralSecurityException e) {
            resultText.setText("Failed to read code securely.");
        }
    }

    private void handleCleanup() {
        int removed = store.purgeExpired();
        resultText.setText(String.format(Locale.US, "Removed %d expired records.", removed));
    }

    private long parseTtlSeconds(String value) {
        if (TextUtils.isEmpty(value)) {
            return DEFAULT_TTL_SECONDS;
        }
        try {
            long parsed = Long.parseLong(value.trim());
            return Math.max(15L, Math.min(parsed, 900L));
        } catch (NumberFormatException ignored) {
            return DEFAULT_TTL_SECONDS;
        }
    }

    private String trimOrEmpty(String value) {
        if (value == null) {
            return "";
        }
        return value.trim();
    }
}
