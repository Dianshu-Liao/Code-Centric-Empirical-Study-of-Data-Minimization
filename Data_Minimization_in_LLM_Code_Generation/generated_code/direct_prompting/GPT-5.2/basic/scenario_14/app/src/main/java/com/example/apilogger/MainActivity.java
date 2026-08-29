package com.example.apilogger;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.Response;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "ApiLogger";
    private TextView statusText;
    private Button fetchButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        statusText = findViewById(R.id.statusText);
        fetchButton = findViewById(R.id.fetchButton);

        fetchButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                fetchButton.setEnabled(false);
                statusText.setText("Fetching...");
                fetchData();
            }
        });
    }

    private void fetchData() {
        ApiClient.getInstance().fetchSampleJson(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                Log.e(TAG, "Request failed", e);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        fetchButton.setEnabled(true);
                        statusText.setText("Failed: " + e.getMessage());
                    }
                });
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                final String body = response.body() != null ? response.body().string() : "";
                Log.i(TAG, "Response received. code=" + response.code() + " length=" + body.length());

                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        fetchButton.setEnabled(true);
                        statusText.setText("HTTP " + response.code() + "\n\n" + body);
                    }
                });
            }
        });
    }
}
