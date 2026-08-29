package com.example;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

/**
 * MainActivity demonstrating Data Minimization compliance:
 * 1. Network API requests are strictly user-initiated via explicit button callbacks.
 * 2. Avoids 'request-all-on-launch' or proactive background fetching.
 * 3. In-memory data is sanitized and cleared during activity teardown/lifecycle transitions.
 */
public class MainActivity extends Activity {

    private ApiService apiService;
    private Button btnFetchData;
    private ProgressBar progressBar;
    private TextView tvStatus;
    private TextView tvResult;

    // Transient in-memory store for fetched data
    private PostModel cachedPost = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        apiService = new ApiService();

        btnFetchData = findViewById(R.id.btn_fetch_data);
        progressBar = findViewById(R.id.progress_bar);
        tvStatus = findViewById(R.id.tv_status);
        tvResult = findViewById(R.id.tv_result);

        // Explicit user-triggered callback requirement:
        // Permission usage (INTERNET) and network fetches occur ONLY on direct user action.
        btnFetchData.setOnClickListener(v -> performUserInitiatedFetch());
    }

    /**
     * Triggers remote data retrieval strictly upon explicit user interaction.
     */
    private void performUserInitiatedFetch() {
        btnFetchData.setEnabled(false);
        progressBar.setVisibility(View.VISIBLE);
        tvStatus.setText("Status: Requesting remote data...");
        tvResult.setText("");

        apiService.fetchPost(new ApiService.ApiCallback() {
            @Override
            public void onSuccess(final PostModel post) {
                runOnUiThread(() -> {
                    cachedPost = post;
                    btnFetchData.setEnabled(true);
                    progressBar.setVisibility(View.GONE);
                    tvStatus.setText("Status: Data fetched successfully (Logged)");
                    
                    String displayContent = "Fetched Resource Details:\n" +
                            "• ID: " + post.getId() + "\n" +
                            "• Title: " + post.getTitle() + "\n\n" +
                            "• Body:\n" + post.getBody();
                    tvResult.setText(displayContent);
                });
            }

            @Override
            public void onError(final String errorMessage) {
                runOnUiThread(() -> {
                    btnFetchData.setEnabled(true);
                    progressBar.setVisibility(View.GONE);
                    tvStatus.setText("Status: Error encountered");
                    tvResult.setText("Error: " + errorMessage);
                });
            }
        });
    }

    @Override
    protected void onStop() {
        super.onStop();
        // Lifecycle Data Hygiene: Clear volatile cached data when activity is no longer visible
        clearSensitiveState();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (apiService != null) {
            apiService.shutdown();
        }
        clearSensitiveState();
    }

    /**
     * Systematic data retention cleanup routine.
     */
    private void clearSensitiveState() {
        cachedPost = null;
    }
}
