package com.bugreporter.ui;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.bugreporter.R;
import com.bugreporter.data.BugReport;
import com.bugreporter.data.DeviceInfoCollector;
import com.bugreporter.util.LogUtils;

/**
 * Main screen: bug‑report form + submission status.
 * <p>
 * No permissions are requested at launch. The only runtime permission
 * (INTERNET) is a normal permission granted at install time — no user prompt
 * needed. If future features require dangerous permissions, each request will
 * be tied to the specific user action that triggers it, never batched together
 * at startup.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    private EditText titleInput;
    private EditText descriptionInput;
    private EditText stepsInput;
    private Spinner severitySpinner;
    private Button submitButton;
    private ProgressBar progressBar;
    private TextView statusText;
    private TextView deviceInfoText;

    private BugReportViewModel viewModel;
    private String selectedSeverity = "medium";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        viewModel = new ViewModelProvider(this).get(BugReportViewModel.class);

        bindViews();
        setupSeveritySpinner();
        showDeviceInfo();
        observeViewModel();

        submitButton.setOnClickListener(v -> onSubmitClicked());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        viewModel.shutdown();
    }

    // ---------- view setup ----------

    private void bindViews() {
        titleInput = findViewById(R.id.input_title);
        descriptionInput = findViewById(R.id.input_description);
        stepsInput = findViewById(R.id.input_steps);
        severitySpinner = findViewById(R.id.spinner_severity);
        submitButton = findViewById(R.id.btn_submit);
        progressBar = findViewById(R.id.progress_bar);
        statusText = findViewById(R.id.text_status);
        deviceInfoText = findViewById(R.id.text_device_info);
    }

    private void setupSeveritySpinner() {
        String[] severities = {"low", "medium", "high", "critical"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, severities);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        severitySpinner.setAdapter(adapter);
        severitySpinner.setSelection(1); // "medium"
        severitySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                selectedSeverity = severities[pos];
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                selectedSeverity = "medium";
            }
        });
    }

    private void showDeviceInfo() {
        DeviceInfoCollector collector = new DeviceInfoCollector(this);
        deviceInfoText.setText(collector.buildDeviceSummary());
    }

    private void observeViewModel() {
        viewModel.getSubmissionState().observe(this, state -> {
            if (state == null) return;
            switch (state) {
                case IDLE:
                    setFormEnabled(true);
                    progressBar.setVisibility(View.GONE);
                    statusText.setVisibility(View.GONE);
                    break;
                case SUBMITTING:
                    setFormEnabled(false);
                    progressBar.setVisibility(View.VISIBLE);
                    statusText.setVisibility(View.VISIBLE);
                    statusText.setText(R.string.submitting);
                    break;
                case SUCCESS:
                    setFormEnabled(true);
                    progressBar.setVisibility(View.GONE);
                    statusText.setVisibility(View.VISIBLE);
                    statusText.setText(R.string.submitted_ok);
                    clearForm();
                    break;
                case FAILURE:
                    setFormEnabled(true);
                    progressBar.setVisibility(View.GONE);
                    statusText.setVisibility(View.VISIBLE);
                    statusText.setText(viewModel.getLastError());
                    break;
            }
        });
    }

    // ---------- actions ----------

    /**
     * User‑initiated submit action. Validates input, saves locally, then
     * attempts to send to the backend.
     */
    private void onSubmitClicked() {
        String title = titleInput.getText().toString().trim();
        String description = descriptionInput.getText().toString().trim();
        String steps = stepsInput.getText().toString().trim();

        if (TextUtils.isEmpty(title)) {
            titleInput.setError(getString(R.string.error_title_required));
            return;
        }
        if (TextUtils.isEmpty(description)) {
            descriptionInput.setError(getString(R.string.error_description_required));
            return;
        }

        DeviceInfoCollector collector = new DeviceInfoCollector(this);

        BugReport report = new BugReport.Builder()
                .setTitle(title)
                .setDescription(description)
                .setStepsToReproduce(steps.isEmpty() ? null : steps)
                .setSeverity(selectedSeverity)
                .setDeviceModel(collector.getDeviceModel())
                .setAndroidVersion(collector.getAndroidVersion())
                .setAppVersion(collector.getAppVersion())
                .setInstanceId(collector.getInstanceId())
                .build();

        if (LogUtils.isDebug()) {
            LogUtils.d(TAG, "submitting report id=" + report.getId());
        }

        viewModel.submitReport(report);

        // Clear inline errors on new submission
        titleInput.setError(null);
        descriptionInput.setError(null);
    }

    private void clearForm() {
        titleInput.setText("");
        descriptionInput.setText("");
        stepsInput.setText("");
        severitySpinner.setSelection(1);
    }

    private void setFormEnabled(boolean enabled) {
        titleInput.setEnabled(enabled);
        descriptionInput.setEnabled(enabled);
        stepsInput.setEnabled(enabled);
        severitySpinner.setEnabled(enabled);
        submitButton.setEnabled(enabled);
    }
}
