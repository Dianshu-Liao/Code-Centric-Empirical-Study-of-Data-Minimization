package com.example.bugreporter;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONException;
import org.json.JSONObject;

public class MainActivity extends AppCompatActivity {

    private EditText titleInput;
    private EditText stepsInput;
    private EditText expectedInput;
    private EditText actualInput;
    private EditText feedbackInput;
    private EditText emailInput;
    private Button submitButton;
    private ProgressBar loadingBar;
    private TextView statusText;

    private BugReportApiClient apiClient;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        titleInput = findViewById(R.id.titleInput);
        stepsInput = findViewById(R.id.stepsInput);
        expectedInput = findViewById(R.id.expectedInput);
        actualInput = findViewById(R.id.actualInput);
        feedbackInput = findViewById(R.id.feedbackInput);
        emailInput = findViewById(R.id.emailInput);
        submitButton = findViewById(R.id.submitButton);
        loadingBar = findViewById(R.id.loadingBar);
        statusText = findViewById(R.id.statusText);

        apiClient = new BugReportApiClient();
        submitButton.setOnClickListener(v -> submitBugReport());
    }

    private void submitBugReport() {
        String title = titleInput.getText().toString().trim();
        String steps = stepsInput.getText().toString().trim();
        String expected = expectedInput.getText().toString().trim();
        String actual = actualInput.getText().toString().trim();
        String feedback = feedbackInput.getText().toString().trim();
        String email = emailInput.getText().toString().trim();

        if (TextUtils.isEmpty(title) || TextUtils.isEmpty(actual) || TextUtils.isEmpty(feedback)) {
            Toast.makeText(this, "Please fill in title, actual behavior, and feedback.", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            JSONObject deviceInfo = DeviceInfoCollector.collect(this);
            BugReport report = new BugReport(
                    title,
                    steps,
                    expected,
                    actual,
                    feedback,
                    email,
                    System.currentTimeMillis(),
                    deviceInfo
            );

            setLoading(true);
            statusText.setText(R.string.submitting);

            apiClient.submitReport(report, new BugReportApiClient.Callback() {
                @Override
                public void onSuccess(String responseBody) {
                    runOnUiThread(() -> {
                        setLoading(false);
                        statusText.setText(getString(R.string.submit_success) + "\n" + responseBody);
                        clearInputs();
                    });
                }

                @Override
                public void onError(String message) {
                    runOnUiThread(() -> {
                        setLoading(false);
                        statusText.setText(getString(R.string.submit_failed) + "\n" + message);
                    });
                }
            });
        } catch (JSONException e) {
            statusText.setText(getString(R.string.submit_failed) + "\n" + e.getMessage());
        }
    }

    private void clearInputs() {
        titleInput.setText("");
        stepsInput.setText("");
        expectedInput.setText("");
        actualInput.setText("");
        feedbackInput.setText("");
        emailInput.setText("");
    }

    private void setLoading(boolean loading) {
        loadingBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        submitButton.setEnabled(!loading);
    }
}
