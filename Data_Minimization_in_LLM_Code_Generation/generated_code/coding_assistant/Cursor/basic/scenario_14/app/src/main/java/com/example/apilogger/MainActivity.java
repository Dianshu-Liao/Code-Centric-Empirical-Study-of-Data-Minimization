package com.example.apilogger;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

public class MainActivity extends AppCompatActivity {
    private final ApiService apiService = new ApiService();

    private TextView statusText;
    private TextView resultText;
    private MaterialButton fetchButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        statusText = findViewById(R.id.statusText);
        resultText = findViewById(R.id.resultText);
        fetchButton = findViewById(R.id.fetchButton);

        fetchButton.setOnClickListener(view -> fetchRemoteData());
    }

    private void fetchRemoteData() {
        fetchButton.setEnabled(false);
        statusText.setText(getString(R.string.status_loading));
        resultText.setText("");

        apiService.fetchTodo(new Callback<ApiResponse>() {
            @Override
            public void onSuccess(ApiResponse data) {
                runOnUiThread(() -> {
                    statusText.setText(getString(R.string.status_success));
                    resultText.setText(data.toString());
                    fetchButton.setEnabled(true);
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    statusText.setText(getString(R.string.status_error));
                    resultText.setText(message);
                    fetchButton.setEnabled(true);
                });
            }
        });
    }
}
