package com.example.fileimporter;

import android.annotation.SuppressLint;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.Button;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Random;

public class MainActivity extends AppCompatActivity {

    private Button btnImportFile;
    private TextView tvLogs;
    private ScrollView scrollView;

    private final ActivityResultLauncher<String> filePickerLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    processFile(uri);
                } else {
                    logMessage("INFO: File selection cancelled.");
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        btnImportFile = findViewById(R.id.btnImportFile);
        tvLogs = findViewById(R.id.tvLogs);
        scrollView = findViewById(R.id.scrollView);

        btnImportFile.setOnClickListener(v -> {
            logMessage("INFO: Opening file picker...");
            filePickerLauncher.launch("*/*");
        });

        logMessage("INFO: App ready. Click 'Import File' to begin.");
    }

    private void processFile(Uri fileUri) {
        // Processing should happen on a background thread to avoid blocking the UI
        new Thread(() -> {
            String fileName = getFileName(fileUri);
            logMessage("----------------------------------------");
            logMessage("START: Processing file '" + fileName + "'");

            try {
                // Simulate Step 1: Reading file
                Thread.sleep(1000);
                logMessage("PROGRESS: Reading file header... OK");

                // Simulate Step 2: Parsing content
                Thread.sleep(1500);
                logMessage("PROGRESS: Parsing content... OK");

                // Simulate a potential random error
                if (new Random().nextBoolean()) {
                    Thread.sleep(500);
                    throw new IOException("Simulated I/O error during data validation.");
                }

                // Simulate Step 3: Finalizing
                Thread.sleep(1000);
                logMessage("PROGRESS: Finalizing import... OK");

                logMessage("SUCCESS: File '" + fileName + "' imported successfully.");

            } catch (Exception e) {
                logMessage("ERROR: " + e.getMessage());
                logMessage("FAILURE: Import failed for file '" + fileName + "'.");
            } finally {
                logMessage("----------------------------------------");
            }
        }).start();
    }

    private void logMessage(final String message) {
        runOnUiThread(() -> {
            String timestamp = new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date());
            tvLogs.append(timestamp + " - " + message + "\n");
            // Auto-scroll to the bottom to show the latest log
            scrollView.post(() -> scrollView.fullScroll(View.FOCUS_DOWN));
        });
    }

    @SuppressLint("Range")
    private String getFileName(Uri uri) {
        String result = null;
        if (uri.getScheme().equals("content")) {
            try (Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    result = cursor.getString(cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME));
                }
            }
        }
        if (result == null) {
            result = uri.getPath();
            int cut = result.lastIndexOf('/');
            if (cut != -1) {
                result = result.substring(cut + 1);
            }
        }
        return result != null ? result : "Unknown File";
    }
}
