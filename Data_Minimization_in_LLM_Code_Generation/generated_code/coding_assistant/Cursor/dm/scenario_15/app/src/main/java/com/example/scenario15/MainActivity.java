package com.example.scenario15;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

public class MainActivity extends AppCompatActivity {

    private TextView statusText;
    private ProcessingLogAdapter logAdapter;
    private final FileImportProcessor fileImportProcessor = new FileImportProcessor();

    private final ActivityResultLauncher<String[]> openDocumentLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::onFileSelected);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        statusText = findViewById(R.id.statusText);
        MaterialButton importButton = findViewById(R.id.importButton);
        RecyclerView logRecyclerView = findViewById(R.id.logRecyclerView);

        logAdapter = new ProcessingLogAdapter();
        logRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        logRecyclerView.setAdapter(logAdapter);

        DataRetentionManager.cleanupExpiredData(this, System.currentTimeMillis());

        importButton.setOnClickListener(v -> {
            appendLog(LogEntry.Level.INFO, "User started local file import.");
            openDocumentLauncher.launch(new String[]{"*/*"});
        });
    }

    private void onFileSelected(Uri uri) {
        if (uri == null) {
            appendLog(LogEntry.Level.ERROR, "No file selected.");
            statusText.setText(R.string.status_error);
            return;
        }

        final int readFlag = Intent.FLAG_GRANT_READ_URI_PERMISSION;
        try {
            getContentResolver().takePersistableUriPermission(uri, readFlag);
        } catch (SecurityException ignored) {
            // Some providers do not grant persistable permissions.
        }

        FileMetadataResolver.FileMetadata metadata = FileMetadataResolver.resolve(getContentResolver(), uri);
        appendLog(LogEntry.Level.INFO, "Selected file: " + metadata.getSafeName());
        appendLog(LogEntry.Level.INFO, "File size bytes: " + metadata.getSizeBytes());

        fileImportProcessor.process(getContentResolver(), uri, metadata.getSizeBytes(), new FileImportProcessor.Callback() {
            @Override
            public void onStarted() {
                runOnUiThread(() -> {
                    statusText.setText(R.string.status_processing);
                    appendLog(LogEntry.Level.INFO, "Processing started.");
                });
            }

            @Override
            public void onProgress(int progressPercent, long processedBytes, long totalBytes) {
                runOnUiThread(() -> {
                    if (progressPercent >= 0) {
                        appendLog(LogEntry.Level.INFO,
                                "Progress " + progressPercent + "% (" + processedBytes + "/" + totalBytes + " bytes)");
                    } else {
                        appendLog(LogEntry.Level.INFO, "Processed bytes: " + processedBytes);
                    }
                });
            }

            @Override
            public void onCompleted(long processedBytes) {
                runOnUiThread(() -> {
                    statusText.setText(R.string.status_done);
                    DataRetentionManager.recordImportTimestamp(MainActivity.this, System.currentTimeMillis());
                    appendLog(LogEntry.Level.INFO, "Processing completed. Total bytes: " + processedBytes);
                });
            }

            @Override
            public void onError(@NonNull String userMessage) {
                runOnUiThread(() -> {
                    statusText.setText(R.string.status_error);
                    appendLog(LogEntry.Level.ERROR, userMessage);
                });
            }
        });
    }

    private void appendLog(LogEntry.Level level, String message) {
        long now = System.currentTimeMillis();
        logAdapter.addEntry(new LogEntry(level, message, now));

        if (level == LogEntry.Level.ERROR) {
            SafeLogger.error(message, null);
        } else {
            SafeLogger.info(message);
        }
    }
}
