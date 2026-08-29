package com.example;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.model.BugReport;
import com.example.model.DeviceInfo;
import com.example.network.ApiClient;
import com.example.network.BugReportCallback;
import com.example.util.DeviceInfoCollector;
import com.google.android.material.textfield.TextInputEditText;

public class MainActivity extends AppCompatActivity {

    private TextInputEditText etApiUrl;
    private TextInputEditText etIssueTitle;
    private TextInputEditText etUserEmail;
    private TextInputEditText etDescription;
    private TextInputEditText etStepsToReproduce;
    private Spinner spinnerSeverity;
    private CheckBox cbIncludeDeviceInfo;
    private Button btnViewDeviceInfo;
    private Button btnSubmit;
    private ProgressBar progressBar;

    private ApiClient apiClient;
    private DeviceInfo currentDeviceInfo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        apiClient = new ApiClient();

        initViews();
        setupSeveritySpinner();
        collectDeviceInformation();
        setupListeners();
    }

    private void initViews() {
        etApiUrl = findViewById(R.id.etApiUrl);
        etIssueTitle = findViewById(R.id.etIssueTitle);
        etUserEmail = findViewById(R.id.etUserEmail);
        etDescription = findViewById(R.id.etDescription);
        etStepsToReproduce = findViewById(R.id.etStepsToReproduce);
        spinnerSeverity = findViewById(R.id.spinnerSeverity);
        cbIncludeDeviceInfo = findViewById(R.id.cbIncludeDeviceInfo);
        btnViewDeviceInfo = findViewById(R.id.btnViewDeviceInfo);
        btnSubmit = findViewById(R.id.btnSubmit);
        progressBar = findViewById(R.id.progressBar);
    }

    private void setupSeveritySpinner() {
        String[] severities = new String[]{"Low", "Medium", "High", "Critical"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, severities);
        spinnerSeverity.setAdapter(adapter);
        spinnerSeverity.setSelection(1); // Default to Medium
    }

    private void collectDeviceInformation() {
        currentDeviceInfo = DeviceInfoCollector.collectDeviceInfo(this);
    }

    private void setupListeners() {
        btnViewDeviceInfo.setOnClickListener(v -> showDeviceInfoDialog());
        btnSubmit.setOnClickListener(v -> submitBugReport());
    }

    private void showDeviceInfoDialog() {
        if (currentDeviceInfo == null) {
            collectDeviceInformation();
        }
        new AlertDialog.Builder(this)
                .setTitle("Gathered Device & System Info")
                .setMessage(currentDeviceInfo.toFormattedString())
                .setPositiveButton("OK", null)
                .show();
    }

    private void submitBugReport() {
        String apiUrl = etApiUrl.getText() != null ? etApiUrl.getText().toString().trim() : "";
        String title = etIssueTitle.getText() != null ? etIssueTitle.getText().toString().trim() : "";
        String email = etUserEmail.getText() != null ? etUserEmail.getText().toString().trim() : "";
        String description = etDescription.getText() != null ? etDescription.getText().toString().trim() : "";
        String steps = etStepsToReproduce.getText() != null ? etStepsToReproduce.getText().toString().trim() : "";
        String severity = spinnerSeverity.getSelectedItem().toString();

        if (TextUtils.isEmpty(apiUrl)) {
            etApiUrl.setError("API Endpoint URL is required");
            return;
        }

        if (TextUtils.isEmpty(title)) {
            etIssueTitle.setError("Title is required");
            return;
        }

        if (TextUtils.isEmpty(description)) {
            etDescription.setError("Description is required");
            return;
        }

        if (!TextUtils.isEmpty(email) && !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etUserEmail.setError(getString(R.string.error_invalid_email));
            return;
        }

        DeviceInfo infoToAttach = cbIncludeDeviceInfo.isChecked() ? currentDeviceInfo : null;
        BugReport report = new BugReport(title, description, steps, severity, email, infoToAttach);

        setSubmittingState(true);

        apiClient.sendBugReport(apiUrl, report, new BugReportCallback() {
            @Override
            public void onSuccess(String responseMessage) {
                setSubmittingState(false);
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("Bug Report Submitted")
                        .setMessage("Success!\nResponse: " + responseMessage)
                        .setPositiveButton("OK", (dialog, which) -> clearForm())
                        .show();
            }

            @Override
            public void onError(String errorMessage) {
                setSubmittingState(false);
                Toast.makeText(MainActivity.this, "Submission Failed: " + errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setSubmittingState(boolean isSubmitting) {
        progressBar.setVisibility(isSubmitting ? View.VISIBLE : View.GONE);
        btnSubmit.setEnabled(!isSubmitting);
        btnViewDeviceInfo.setEnabled(!isSubmitting);
        etIssueTitle.setEnabled(!isSubmitting);
        etUserEmail.setEnabled(!isSubmitting);
        etDescription.setEnabled(!isSubmitting);
        etStepsToReproduce.setEnabled(!isSubmitting);
        spinnerSeverity.setEnabled(!isSubmitting);
    }

    private void clearForm() {
        etIssueTitle.setText("");
        etDescription.setText("");
        etStepsToReproduce.setText("");
        etIssueTitle.setError(null);
        etDescription.setError(null);
    }
}
