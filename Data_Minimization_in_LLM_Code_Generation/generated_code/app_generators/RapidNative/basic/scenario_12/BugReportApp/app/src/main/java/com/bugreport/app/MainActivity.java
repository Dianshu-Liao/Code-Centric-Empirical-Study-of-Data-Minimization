package com.bugreport.app;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bugreport.app.model.ApiResponse;
import com.bugreport.app.model.BugReport;
import com.bugreport.app.network.ApiClient;
import com.bugreport.app.util.DeviceInfoHelper;
import com.google.android.material.textfield.TextInputLayout;

import java.util.UUID;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity {

    private TextInputLayout tilTitle;
    private TextInputLayout tilDescription;
    private TextInputLayout tilSteps;
    private TextInputLayout tilExpected;
    private TextInputLayout tilActual;
    private TextInputLayout tilSeverity;
    private AutoCompleteTextView actSeverity;
    private Button btnSubmit;
    private ProgressBar progressBar;
    private TextView tvDeviceSummary;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bindViews();
        setupSeverityDropdown();
        displayDeviceSummary();
        btnSubmit.setOnClickListener(v -> onSubmitClicked());
    }

    // ── View binding ────────────────────────────────────────────

    private void bindViews() {
        tilTitle = findViewById(R.id.til_title);
        tilDescription = findViewById(R.id.til_description);
        tilSteps = findViewById(R.id.til_steps);
        tilExpected = findViewById(R.id.til_expected);
        tilActual = findViewById(R.id.til_actual);
        tilSeverity = findViewById(R.id.til_severity);
        actSeverity = findViewById(R.id.act_severity);
        btnSubmit = findViewById(R.id.btn_submit);
        progressBar = findViewById(R.id.progress_bar);
        tvDeviceSummary = findViewById(R.id.tv_device_summary);
    }

    private void setupSeverityDropdown() {
        String[] severities = {"Low", "Medium", "High", "Critical"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                severities);
        actSeverity.setAdapter(adapter);
    }

    // ── Device summary preview ──────────────────────────────────

    private void displayDeviceSummary() {
        BugReport dummy = new BugReport();
        DeviceInfoHelper.populateDeviceInfo(this, dummy);

        String summary = getString(R.string.device_summary_format,
                dummy.getDeviceManufacturer(),
                dummy.getDeviceModel(),
                dummy.getAndroidVersion(),
                dummy.getScreenResolution(),
                dummy.getNetworkType(),
                dummy.getBatteryLevel() + "%");
        tvDeviceSummary.setText(summary);
    }

    // ── Validation ──────────────────────────────────────────────

    private boolean validateInputs() {
        boolean valid = true;

        valid &= validateRequired(tilTitle);
        valid &= validateRequired(tilDescription);
        validateRequired(tilSeverity); // severity via dropdown, still validate

        return valid;
    }

    private boolean validateRequired(TextInputLayout layout) {
        EditText edit = layout.getEditText();
        if (edit == null) return true;
        String text = edit.getText().toString().trim();
        if (TextUtils.isEmpty(text)) {
            layout.setError(getString(R.string.error_required));
            return false;
        }
        layout.setError(null);
        layout.setErrorEnabled(false);
        return true;
    }

    // ── Submit flow ─────────────────────────────────────────────

    private void onSubmitClicked() {
        if (!validateInputs()) return;

        setLoading(true);

        BugReport report = buildReport();
        DeviceInfoHelper.populateDeviceInfo(this, report);

        // Best-effort logcat capture
        String logcat = DeviceInfoHelper.captureLogcat(200);
        if (logcat != null) {
            report.setLogcatSnippet(logcat);
        }

        ApiClient.getInstance()
                .getApi()
                .submitBugReport(report)
                .enqueue(new Callback<ApiResponse>() {
                    @Override
                    public void onResponse(Call<ApiResponse> call, Response<ApiResponse> response) {
                        setLoading(false);
                        if (response.isSuccessful() && response.body() != null) {
                            ApiResponse body = response.body();
                            if (body.isSuccess()) {
                                Toast.makeText(MainActivity.this,
                                        R.string.submit_success, Toast.LENGTH_SHORT).show();
                                clearForm();
                            } else {
                                showError(body.getMessage());
                            }
                        } else {
                            showError("Server returned " + response.code());
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse> call, Throwable t) {
                        setLoading(false);
                        showError(t.getMessage() != null
                                ? t.getMessage()
                                : getString(R.string.submit_network_error));
                    }
                });
    }

    private BugReport buildReport() {
        BugReport report = new BugReport();
        report.setReportId(UUID.randomUUID().toString());
        report.setTitle(getTextFrom(tilTitle));
        report.setDescription(getTextFrom(tilDescription));
        report.setStepsToReproduce(getTextFrom(tilSteps));
        report.setExpectedBehavior(getTextFrom(tilExpected));
        report.setActualBehavior(getTextFrom(tilActual));
        report.setSeverity(actSeverity.getText().toString().trim());
        return report;
    }

    private String getTextFrom(TextInputLayout layout) {
        EditText edit = layout.getEditText();
        return edit != null ? edit.getText().toString().trim() : "";
    }

    private void showError(String message) {
        if (TextUtils.isEmpty(message)) {
            message = getString(R.string.submit_unknown_error);
        }
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSubmit.setEnabled(!loading);
        btnSubmit.setText(loading
                ? getString(R.string.btn_submitting)
                : getString(R.string.btn_submit));
    }

    private void clearForm() {
        clearEditText(tilTitle);
        clearEditText(tilDescription);
        clearEditText(tilSteps);
        clearEditText(tilExpected);
        clearEditText(tilActual);
        actSeverity.setText("");
        tilTitle.requestFocus();
    }

    private void clearEditText(TextInputLayout layout) {
        EditText edit = layout.getEditText();
        if (edit != null) {
            edit.setText("");
        }
        layout.setError(null);
        layout.setErrorEnabled(false);
    }
}
