package com.example.dataminimizationapp;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.dataminimizationapp.api.ApiClient;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private Button fetchDataButton;
    private TextView resultTextView;

    // Use a single-threaded executor to run network operations off the main thread.
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    // Handler to post results back to the main thread.
    private final Handler mainThreadHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        fetchDataButton = findViewById(R.id.fetchDataButton);
        resultTextView = findViewById(R.id.resultTextView);

        // DATA MINIMIZATION: Permission requests are tied to a user-initiated feature.
        // While INTERNET is a normal permission, this principle applies to runtime permissions.
        // The network call is only made when the user explicitly clicks this button.
        fetchDataButton.setOnClickListener(v -> fetchRemoteData());
    }

    private void fetchRemoteData() {
        // Disable the button to prevent multiple concurrent requests.
        fetchDataButton.setEnabled(false);
        resultTextView.setText(R.string.fetching_data);

        executorService.execute(() -> {
            // This block runs on a background thread.
            final String result = ApiClient.fetchPublicData();

            // Post the result back to the main thread to update the UI.
            mainThreadHandler.post(() -> {
                if (result != null) {
                    resultTextView.setText(result);
                } else {
                    resultTextView.setText(R.string.fetch_failed);
                }
                // Re-enable the button after the operation is complete.
                fetchDataButton.setEnabled(true);
            });
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Shut down the executor service to release resources.
        executorService.shutdown();
    }
}
