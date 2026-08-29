package com.example.scenario14;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.scenario14.network.ApiClient;

import java.io.IOException;

public class MainActivity extends AppCompatActivity {

    private TextView resultText;
    private Button fetchButton;
    private final ApiClient apiClient = new ApiClient();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        resultText = findViewById(R.id.result_text);
        fetchButton = findViewById(R.id.fetch_button);

        fetchButton.setOnClickListener(v -> {
            fetchButton.setEnabled(false);
            resultText.setText(R.string.loading_text);
            fetchPost();
        });
    }

    private void fetchPost() {
        apiClient.fetchPost(new ApiClient.ApiCallback() {
            @Override
            public void onSuccess(@NonNull String body) {
                runOnUiThread(() -> {
                    fetchButton.setEnabled(true);
                    resultText.setText(body);
                });
            }

            @Override
            public void onFailure(@NonNull IOException exception) {
                runOnUiThread(() -> {
                    fetchButton.setEnabled(true);
                    resultText.setText(getString(R.string.error_prefix, exception.getMessage()));
                });
            }
        });
    }
}
