package com.example.datalogger;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "DataLoggerApp";
    private static final String API_URL = "https://jsonplaceholder.typicode.com/posts/1";

    private Button fetchDataButton;
    private TextView resultTextView;
    private ProgressBar progressBar;

    // Executor for background tasks and Handler for UI updates
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        fetchDataButton = findViewById(R.id.fetchDataButton);
        resultTextView = findViewById(R.id.resultTextView);
        progressBar = findViewById(R.id.progressBar);

        fetchDataButton.setOnClickListener(v -> {
            fetchRemoteData();
        });
    }

    private void fetchRemoteData() {
        // Show progress bar and clear previous results
        setLoadingState(true);
        resultTextView.setText("");

        // Execute network call on a background thread
        executor.execute(() -> {
            HttpURLConnection urlConnection = null;
            StringBuilder result = new StringBuilder();
            int responseCode = -1;

            try {
                // --- LOGGING REQUEST ---
                Log.i(TAG, "Request URL: " + API_URL);
                URL url = new URL(API_URL);
                urlConnection = (HttpURLConnection) url.openConnection();
                urlConnection.setRequestMethod("GET");
                urlConnection.setConnectTimeout(10000); // 10 seconds
                urlConnection.setReadTimeout(10000);    // 10 seconds

                responseCode = urlConnection.getResponseCode();

                // --- LOGGING RESPONSE CODE ---
                Log.i(TAG, "Response Code: " + responseCode);

                InputStream inputStream;
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    inputStream = urlConnection.getInputStream();
                } else {
                    inputStream = urlConnection.getErrorStream();
                }

                if (inputStream != null) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
                    String line;
                    while ((line = reader.readLine()) != null) {
                        result.append(line).append("\n");
                    }
                    reader.close();
                } else {
                    result.append("Error: No data received from server.");
                }

            } catch (IOException e) {
                Log.e(TAG, "Error during network request", e);
                result.append("Error fetching data: ").append(e.getMessage());
            } finally {
                if (urlConnection != null) {
                    urlConnection.disconnect();
                }
            }

            // --- LOGGING RESPONSE BODY ---
            Log.d(TAG, "Response Body:\n" + result.toString());

            // Post the result back to the main thread to update the UI
            final String finalResult = result.toString();
            final int finalResponseCode = responseCode;
            handler.post(() -> {
                setLoadingState(false);
                resultTextView.setText("Response Code: " + finalResponseCode + "\n\n" + finalResult);
            });
        });
    }

    private void setLoadingState(boolean isLoading) {
        if (isLoading) {
            progressBar.setVisibility(View.VISIBLE);
            fetchDataButton.setEnabled(false);
        } else {
            progressBar.setVisibility(View.GONE);
            fetchDataButton.setEnabled(true);
        }
    }
}
