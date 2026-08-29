package com.example.bugreporter;

import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.bugreporter.databinding.ActivityMainBinding;
import com.example.bugreporter.network.ApiClient;

import org.json.JSONException;
import org.json.JSONObject;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.submitButton.setOnClickListener(v -> handleSubmit());
    }

    private void handleSubmit() {
        String feedback = binding.feedbackEditText.getText().toString().trim();
        if (feedback.isEmpty()) {
            Toast.makeText(this, R.string.feedback_cannot_be_empty, Toast.LENGTH_SHORT).show();
            return;
        }

        // The submission process is explicitly tied to a user-initiated feature (button click).
        submitBugReport(feedback);
    }

    private void submitBugReport(String feedback) {
        setLoadingState(true);

        // Create a JSON payload with minimal, non-sensitive device information.
        // Avoids persistent or hardware identifiers.
        JSONObject reportJson = new JSONObject();
        try {
            reportJson.put("feedback", feedback); // User-provided content.
            reportJson.put("device_manufacturer", Build.MANUFACTURER);
            reportJson.put("device_model", Build.MODEL);
            reportJson.put("android_version", Build.VERSION.RELEASE);
            reportJson.put("app_version_code", BuildConfig.VERSION_CODE);
        } catch (JSONException e) {
            // This should not happen with static keys.
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error creating JSON payload", e);
            }
            setLoadingState(false);
            Toast.makeText(this, R.string.error_generic, Toast.LENGTH_SHORT).show();
            return;
        }

        ApiClient.submitReport(reportJson.toString(), new ApiClient.ApiCallback() {
            @Override
            public void onSuccess() {
                // Avoid logging raw user input or sensitive data.
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Report submitted successfully.");
                }
                Toast.makeText(MainActivity.this, R.string.report_submitted_successfully, Toast.LENGTH_LONG).show();
                binding.feedbackEditText.setText(""); // Clear input on success
                setLoadingState(false);
            }

            @Override
            public void onFailure(Exception e) {
                // Guard log statements to avoid leaking info in production.
                if (BuildConfig.DEBUG) {
                    Log.e(TAG, "Report submission failed", e);
                }
                Toast.makeText(MainActivity.this, R.string.report_submission_failed, Toast.LENGTH_SHORT).show();
                setLoadingState(false);
            }
        });
    }

    private void setLoadingState(boolean isLoading) {
        if (isLoading) {
            binding.submitButton.setEnabled(false);
            binding.progressBar.setVisibility(View.VISIBLE);
        } else {
            binding.submitButton.setEnabled(true);
            binding.progressBar.setVisibility(View.GONE);
        }
    }
}
