package com.example.bugreporter;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.io.IOException;

public class MainActivity extends AppCompatActivity {

    private EditText editSummary;
    private EditText editSteps;
    private EditText editExpected;
    private EditText editActual;
    private EditText editEmailOptional;
    private Button btnSubmit;
    private ProgressBar progress;
    private TextView txtStatus;

    private final BugReportApiClient apiClient = new BugReportApiClient();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        editSummary = findViewById(R.id.editSummary);
        editSteps = findViewById(R.id.editSteps);
        editExpected = findViewById(R.id.editExpected);
        editActual = findViewById(R.id.editActual);
        editEmailOptional = findViewById(R.id.editEmailOptional);
        btnSubmit = findViewById(R.id.btnSubmit);
        progress = findViewById(R.id.progress);
        txtStatus = findViewById(R.id.txtStatus);

        progress.setVisibility(View.GONE);

        btnSubmit.setOnClickListener(v -> submit());
    }

    private void setUiBusy(boolean busy) {
        btnSubmit.setEnabled(!busy);
        progress.setVisibility(busy ? View.VISIBLE : View.GONE);
    }

    private void submit() {
        txtStatus.setText("");

        String summary = safeTrim(editSummary.getText() != null ? editSummary.getText().toString() : "");
        String steps = safeTrim(editSteps.getText() != null ? editSteps.getText().toString() : "");
        String expected = safeTrim(editExpected.getText() != null ? editExpected.getText().toString() : "");
        String actual = safeTrim(editActual.getText() != null ? editActual.getText().toString() : "");
        String email = safeTrim(editEmailOptional.getText() != null ? editEmailOptional.getText().toString() : "");

        if (TextUtils.isEmpty(summary)) {
            editSummary.setError(getString(R.string.error_required));
            return;
        }

        // Data minimization: do not send raw email unless user explicitly provides it.
        // Also redact obvious PII patterns from free-text fields before sending.
        BugReportPayload payload = new BugReportPayload(
                Redaction.redact(summary),
                Redaction.redact(steps),
                Redaction.redact(expected),
                Redaction.redact(actual),
                TextUtils.isEmpty(email) ? null : Redaction.redact(email),
                DeviceInfoCollector.collect(this)
        );

        setUiBusy(true);

        apiClient.submitBugReport(payload, new BugReportApiClient.Callback() {
            @Override
            public void onSuccess(int httpCode, String responseBody) {
                runOnUiThread(() -> {
                    setUiBusy(false);
                    txtStatus.setText(getString(R.string.submitted_ok, httpCode));
                    clearForm();
                });
            }

            @Override
            public void onError(IOException e, @Nullable Integer httpCode, @Nullable String responseBody) {
                runOnUiThread(() -> {
                    setUiBusy(false);
                    String msg = getString(R.string.submitted_fail);
                    if (BuildConfig.DEBUG) {
                        msg = msg + "\n" + (e != null ? e.getClass().getSimpleName() : "Error")
                                + (httpCode != null ? (" HTTP " + httpCode) : "");
                    }
                    txtStatus.setText(msg);
                });
            }
        });
    }

    private void clearForm() {
        editSummary.setText("");
        editSteps.setText("");
        editExpected.setText("");
        editActual.setText("");
        // Keep optional email to reduce re-entry friction; user can remove it.
    }

    private static String safeTrim(String s) {
        return s == null ? "" : s.trim();
    }
}
