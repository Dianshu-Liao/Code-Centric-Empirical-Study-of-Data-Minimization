package com.example.bugreporter;

import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.bugreporter.model.BugReport;
import com.example.bugreporter.network.ApiService;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private EditText feedbackEditText;
    private Button submitButton;

    // Executor for background tasks and Handler for UI updates
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        feedbackEditText = findViewById(R.id.feedbackEditText);
        submitButton = findViewById(R.id.submitButton);

        submitButton.setOnClickListener(v -> handleSubmit());
    }

    private void handleSubmit() {
        String feedback = feedbackEditText.getText().toString().trim();

        if (feedback.isEmpty()) {
            Toast.makeText(this, R.string.feedback_empty_error, Toast.LENGTH_SHORT).show();
            return;
        }

        // Disable button to prevent multiple submissions
        submitButton.setEnabled(false);

        // Collect device information
        String deviceModel = Build.MODEL;
        String deviceManufacturer = Build.MANUFACTURER;
        String androidVersion = Build.VERSION.RELEASE;

        // Create a BugReport object
        BugReport report = new BugReport(feedback, deviceModel, deviceManufacturer, androidVersion);

        // Execute network call on a background thread
        executorService.execute(() -> {
            boolean success = ApiService.submitBugReport(report);

            // Post the result back to the main thread
            handler.post(() -> handleResult(success));
        });
    }

    private void handleResult(boolean success) {
        // Re-enable the button
        submitButton.setEnabled(true);

        if (success) {
            Toast.makeText(this, R.string.submission_success, Toast.LENGTH_LONG).show();
            feedbackEditText.setText(""); // Clear the input field on success
        } else {
            Toast.makeText(this, R.string.submission_failed, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // It's good practice to shut down the executor service
        executorService.shutdown();
    }
}
