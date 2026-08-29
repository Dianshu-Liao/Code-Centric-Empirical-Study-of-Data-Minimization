package com.example.remotelogger;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import java.io.IOException;

public class MainActivity extends AppCompatActivity {

    private TextView statusText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        statusText = findViewById(R.id.statusText);
        Button fetchButton = findViewById(R.id.fetchButton);

        fetchButton.setOnClickListener(v -> {
            statusText.setText(R.string.status_fetching);

            // User-initiated network action (no "request-on-launch" pattern).
            ApiClient.fetchJson(new ApiClient.Callback() {
                @Override
                public void onSuccess(@NonNull String body) {
                    runOnUiThread(() -> statusText.setText(getString(R.string.status_success, body.length())));
                }

                @Override
                public void onError(@NonNull IOException e) {
                    runOnUiThread(() -> statusText.setText(getString(R.string.status_error, e.getClass().getSimpleName())));
                }
            });
        });
    }
}
