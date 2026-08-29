package com.example.fileprocessor;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "FileProcessor";

    private TextView logTextView;
    private ScrollView logScrollView;
    private Button selectFileButton;

    // Executor for background file processing
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();

    // ActivityResultLauncher for the file picker
    private final ActivityResultLauncher<Intent> filePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    if (uri != null) {
                        // Process the selected file in the background
                        processFile(uri);
                    } else {
                        logError("Failed to get file URI.");
                    }
                } else {
                    logMessage("File selection cancelled.");
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        logTextView = findViewById(R.id.logTextView);
        logScrollView = findViewById(R.id.logScrollView);
        selectFileButton = findViewById(R.id.selectFileButton);

        // Data Minimization Compliance:
        // The permission request (via SAF) is explicitly tied to this user-initiated feature.
        // It is not requested on launch or in a lifecycle method without a user callback.
        selectFileButton.setOnClickListener(v -> openFilePicker());

        logMessage("App ready. Please select a file to process.");
    }

    private void openFilePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*"); // Allow any file type
        filePickerLauncher.launch(intent);
    }

    private void processFile(final Uri uri) {
        // Disable button during processing
        selectFileButton.setEnabled(false);
        logMessage("Starting file processing...");

        executorService.submit(() -> {
            String fileName = getFileName(uri);
            logMessage("Processing file: " + fileName);

            // Data Minimization Compliance:
            // Accessing ContentProvider (from SAF) with an explicit projection to get only the display name.
            // This avoids retrieving unnecessary columns.
            try (InputStream inputStream = getContentResolver().openInputStream(uri);
                 BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {

                if (inputStream == null) {
                    logError("Could not open input stream for the selected file.");
                    return;
                }

                String line;
                int lineCount = 0;
                while ((line = reader.readLine()) != null) {
                    // Simulate processing each line
                    lineCount++;
                    if (lineCount % 100 == 0) {
                        logMessage("Processed " + lineCount + " lines...");
                    }
                }
                logMessage("Processing complete. Total lines: " + lineCount);

            } catch (IOException e) {
                logError("Error reading file: " + e.getMessage());
            } catch (Exception e) {
                logError("An unexpected error occurred: " + e.getMessage());
            } finally {
                // Re-enable button on the UI thread
                runOnUiThread(() -> selectFileButton.setEnabled(true));
            }
        });
    }

    private String getFileName(Uri uri) {
        String fileName = "Unknown";
        // Data Minimization Compliance:
        // Querying a system ContentProvider with an explicit projection.
        String[] projection = {OpenableColumns.DISPLAY_NAME};
        try (Cursor cursor = getContentResolver().query(uri, projection, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (nameIndex != -1) {
                    fileName = cursor.getString(nameIndex);
                }
            }
        } catch (Exception e) {
            // Guard log statements to avoid logging sensitive info in production.
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Failed to get file name", e);
            }
        }
        return fileName;
    }

    private void logMessage(final String message) {
        // Data Minimization Compliance:
        // Guard log statements to suppress output in production builds.
        // Avoids logging potentially sensitive data like filenames in release versions.
        if (BuildConfig.DEBUG) {
            Log.d(TAG, message);
        }
        updateLogView("INFO: " + message);
    }

    private void logError(final String message) {
        if (BuildConfig.DEBUG) {
            Log.e(TAG, message);
        }
        updateLogView("ERROR: " + message);
    }

    private void updateLogView(final String text) {
        // All UI updates must be on the main thread
        runOnUiThread(() -> {
            logTextView.append(text + "\n");
            // Auto-scroll to the bottom
            logScrollView.post(() -> logScrollView.fullScroll(View.FOCUS_DOWN));
        });
    }
}
