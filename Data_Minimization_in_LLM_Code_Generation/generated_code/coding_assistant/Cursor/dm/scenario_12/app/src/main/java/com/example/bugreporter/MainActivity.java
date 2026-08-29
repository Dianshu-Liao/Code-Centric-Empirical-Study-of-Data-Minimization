package com.example.bugreporter;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private EditText feedbackInput;
    private TextView statusText;
    private Button submitButton;
    private BugReportRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        feedbackInput = findViewById(R.id.feedbackInput);
        statusText = findViewById(R.id.statusText);
        submitButton = findViewById(R.id.submitButton);

        BugReportApiClient apiClient = new BugReportApiClient("https://example.com/api/bug-reports");
        DeviceInfoCollector deviceInfoCollector = new DeviceInfoCollector(this);
        TokenProvider tokenProvider = new TokenProvider();
        SecureLocalStore secureLocalStore = new SecureLocalStore(this);
        repository = new BugReportRepository(
                apiClient,
                deviceInfoCollector,
                tokenProvider,
                secureLocalStore
        );

        submitButton.setOnClickListener(v -> submitBugReport());

        repository.retryPendingIfAvailable();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (repository != null) {
            repository.shutdown();
        }
    }

    private void submitBugReport() {
        String rawFeedback = feedbackInput.getText().toString();
        if (TextUtils.isEmpty(rawFeedback.trim())) {
            statusText.setText(R.string.status_empty);
            return;
        }

        submitButton.setEnabled(false);
        statusText.setText(R.string.status_submitting);

        repository.submitFeedback(rawFeedback, new BugReportRepository.SubmitCallback() {
            @Override
            public void onSuccess() {
                submitButton.setEnabled(true);
                statusText.setText(R.string.status_success);
                feedbackInput.setText("");
            }

            @Override
            public void onFailure(@NonNull String safeMessage) {
                submitButton.setEnabled(true);
                statusText.setText(R.string.status_failed);
            }
        });
    }
}
