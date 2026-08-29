package com.example.bugreporter;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Spinner;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;

import java.util.Arrays;
import java.util.List;

import com.example.bugreporter.databinding.ActivityMainBinding;
import com.example.bugreporter.model.BugReport;
import com.example.bugreporter.model.DeviceInfo;
import com.example.bugreporter.network.BugReportService;
import com.example.bugreporter.network.SubmissionResult;
import com.example.bugreporter.util.DeviceInfoCollector;

/**
 * Screen where the user enters bug feedback. Device information is collected
 * automatically and both are submitted to the backend API.
 */
public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private BugReportService bugReportService;
    private DeviceInfo deviceInfo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        bugReportService = new BugReportService(BuildConfig.BUG_REPORT_ENDPOINT);
        deviceInfo = DeviceInfoCollector.collect(this);

        setUpSeveritySpinner();
        showDeviceSummary();

        binding.buttonSubmit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                submitReport();
            }
        });
    }

    private void setUpSeveritySpinner() {
        List<String> severities = Arrays.asList("Low", "Medium", "High", "Critical");
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, severities);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        Spinner spinner = binding.spinnerSeverity;
        spinner.setAdapter(adapter);
        spinner.setSelection(1); // default to "Medium"
    }

    private void showDeviceSummary() {
        String summary = getString(
                R.string.device_summary,
                deviceInfo.manufacturer,
                deviceInfo.model,
                deviceInfo.androidVersion,
                deviceInfo.sdkInt,
                deviceInfo.appVersionName);
        binding.textDeviceSummary.setText(summary);
    }

    private void submitReport() {
        TextInputEditText titleField = binding.editTitle;
        TextInputEditText descriptionField = binding.editDescription;
        TextInputEditText emailField = binding.editEmail;

        String title = valueOf(titleField);
        String description = valueOf(descriptionField);
        String email = valueOf(emailField);
        String severity = (String) binding.spinnerSeverity.getSelectedItem();

        if (TextUtils.isEmpty(title)) {
            binding.layoutTitle.setError(getString(R.string.error_title_required));
            return;
        }
        binding.layoutTitle.setError(null);

        if (TextUtils.isEmpty(description)) {
            binding.layoutDescription.setError(getString(R.string.error_description_required));
            return;
        }
        binding.layoutDescription.setError(null);

        BugReport report = new BugReport(
                title,
                description,
                severity,
                email,
                System.currentTimeMillis(),
                deviceInfo);

        setSubmitting(true);
        bugReportService.submit(report, new BugReportService.Callback() {
            @Override
            public void onResult(SubmissionResult result) {
                setSubmitting(false);
                Snackbar.make(binding.getRoot(), result.message, Snackbar.LENGTH_LONG).show();
                if (result.success) {
                    clearForm();
                }
            }
        });
    }

    private void clearForm() {
        binding.editTitle.setText("");
        binding.editDescription.setText("");
        binding.editEmail.setText("");
        binding.spinnerSeverity.setSelection(1);
    }

    private void setSubmitting(boolean submitting) {
        binding.progressBar.setVisibility(submitting ? View.VISIBLE : View.GONE);
        binding.buttonSubmit.setEnabled(!submitting);
    }

    private String valueOf(TextInputEditText field) {
        return field.getText() == null ? "" : field.getText().toString().trim();
    }

    @Override
    protected void onDestroy() {
        if (bugReportService != null) {
            bugReportService.shutdown();
        }
        super.onDestroy();
    }
}
