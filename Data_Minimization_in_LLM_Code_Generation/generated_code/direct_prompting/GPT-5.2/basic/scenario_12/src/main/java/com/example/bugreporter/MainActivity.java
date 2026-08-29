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

import com.example.bugreporter.net.ApiClient;
import com.example.bugreporter.net.ApiResponse;
import com.example.bugreporter.report.BugReport;
import com.example.bugreporter.report.DeviceInfo;

public class MainActivity extends AppCompatActivity {

    // TODO: Replace with your backend endpoint.
    // Expected: POST JSON to this URL.
    private static final String BUG_REPORT_URL = "https://example.com/api/bugreports";

    private EditText etEmail, etSubject, etDescription, etSteps, etExpected, etActual, etLogs;
    private Button btnSubmit;
    private ProgressBar progress;
    private TextView tvStatus;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etEmail = findViewById(R.id.etEmail);
        etSubject = findViewById(R.id.etSubject);
        etDescription = findViewById(R.id.etDescription);
        etSteps = findViewById(R.id.etSteps);
        etExpected = findViewById(R.id.etExpected);
        etActual = findViewById(R.id.etActual);
        etLogs = findViewById(R.id.etLogs);

        btnSubmit = findViewById(R.id.btnSubmit);
        progress = findViewById(R.id.progress);
        tvStatus = findViewById(R.id.tvStatus);

        btnSubmit.setOnClickListener(v -> submit());
    }

    private void submit() {
        tvStatus.setText("");

        String email = safe(etEmail);
        String subject = safe(etSubject);
        String description = safe(etDescription);
        String steps = safe(etSteps);
        String expected = safe(etExpected);
        String actual = safe(etActual);
        String logs = safe(etLogs);

        if (TextUtils.isEmpty(subject) || TextUtils.isEmpty(description)) {
            tvStatus.setText(getString(R.string.error_missing));
            return;
        }

        BugReport report = new BugReport();
        report.email = email;
        report.subject = subject;
        report.description = description;
        report.stepsToReproduce = steps;
        report.expectedResult = expected;
        report.actualResult = actual;
        report.logs = logs;
        report.device = DeviceInfo.collect(this);

        setLoading(true);

        ApiClient.postJson(BUG_REPORT_URL, report.toJson(), new ApiClient.Callback() {
            @Override
            public void onComplete(ApiResponse response) {
                runOnUiThread(() -> {
                    setLoading(false);
                    if (response != null && response.isSuccessful()) {
                        tvStatus.setText(getString(R.string.success));
                        clearForm();
                    } else {
                        tvStatus.setText(getString(R.string.error_network));
                    }
                });
            }
        });
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSubmit.setEnabled(!loading);
        btnSubmit.setText(loading ? getString(R.string.submitting) : getString(R.string.submit));
    }

    private void clearForm() {
        etSubject.setText("");
        etDescription.setText("");
        etSteps.setText("");
        etExpected.setText("");
        etActual.setText("");
        etLogs.setText("");
    }

    private static String safe(EditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }
}
