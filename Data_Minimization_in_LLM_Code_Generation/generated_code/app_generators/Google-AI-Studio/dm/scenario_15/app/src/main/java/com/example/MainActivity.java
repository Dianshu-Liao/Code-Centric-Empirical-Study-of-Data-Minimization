package com.example;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

/**
 * Main Activity written in Java implementing local file import & progress/error logging.
 * Adheres strictly to Data Minimization Compliance:
 * - Uses Storage Access Framework (SAF) via OpenDocument / GetContent without declaring runtime storage permissions.
 * - Queries ContentResolver using explicit projection whitelist for OpenableColumns.
 * - Suppresses sensitive logs in release builds and sanitizes inputs.
 */
public class MainActivity extends AppCompatActivity implements LogManager.LogListener {

    private Button btnSelectFile;
    private Button btnProcessFile;
    private Button btnClearLogs;
    private Button btnFilterAll;
    private Button btnFilterInfo;
    private Button btnFilterProgress;
    private Button btnFilterError;

    private TextView tvSelectedFileInfo;
    private TextView tvProgressStatus;
    private TextView tvProgressPercent;
    private ProgressBar progressBar;

    private RecyclerView rvLogs;
    private LogAdapter logAdapter;

    private FileMetadata selectedMetadata;
    private FileProcessor fileProcessor;

    // Storage Access Framework launcher (No dangerous permissions requested)
    private final ActivityResultLauncher<String[]> filePickerLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    onFileSelected(uri);
                } else {
                    LogManager.getInstance().info("File selection canceled by user.");
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        setupListeners();

        fileProcessor = new FileProcessor(getContentResolver());
        LogManager.getInstance().addListener(this);

        LogManager.getInstance().info("Application initialized in compliance mode.");
        LogManager.getInstance().info("Data Minimization: Zero unneeded permissions declared in manifest.");
    }

    private void initViews() {
        btnSelectFile = findViewById(R.id.btn_select_file);
        btnProcessFile = findViewById(R.id.btn_process_file);
        btnClearLogs = findViewById(R.id.btn_clear_logs);

        btnFilterAll = findViewById(R.id.btn_filter_all);
        btnFilterInfo = findViewById(R.id.btn_filter_info);
        btnFilterProgress = findViewById(R.id.btn_filter_progress);
        btnFilterError = findViewById(R.id.btn_filter_error);

        tvSelectedFileInfo = findViewById(R.id.tv_selected_file_info);
        tvProgressStatus = findViewById(R.id.tv_progress_status);
        tvProgressPercent = findViewById(R.id.tv_progress_percent);
        progressBar = findViewById(R.id.progress_bar);

        rvLogs = findViewById(R.id.rv_logs);
        rvLogs.setLayoutManager(new LinearLayoutManager(this));

        logAdapter = new LogAdapter();
        rvLogs.setAdapter(logAdapter);
        logAdapter.setLogs(LogManager.getInstance().getLogs());
    }

    private void setupListeners() {
        // Tied explicitly to user action (Data Minimization: No request-all-on-launch)
        btnSelectFile.setOnClickListener(v -> {
            // Pick any mime type local document using Storage Access Framework
            filePickerLauncher.launch(new String[]{"*/*"});
        });

        btnProcessFile.setOnClickListener(v -> {
            if (selectedMetadata != null) {
                startProcessing();
            } else {
                Toast.makeText(this, "Please select a file first", Toast.LENGTH_SHORT).show();
            }
        });

        btnClearLogs.setOnClickListener(v -> {
            LogManager.getInstance().clearLogs();
        });

        btnFilterAll.setOnClickListener(v -> logAdapter.filterByLevel(null));
        btnFilterInfo.setOnClickListener(v -> logAdapter.filterByLevel(LogLevel.INFO));
        btnFilterProgress.setOnClickListener(v -> logAdapter.filterByLevel(LogLevel.PROGRESS));
        btnFilterError.setOnClickListener(v -> logAdapter.filterByLevel(LogLevel.ERROR));
    }

    private void onFileSelected(Uri uri) {
        // Query metadata using explicit projection map
        selectedMetadata = FileMetadata.fromUri(getContentResolver(), uri);

        String infoText = "File: " + selectedMetadata.getDisplayName() + "\n" +
                "Size: " + selectedMetadata.getFormattedSize() + "\n" +
                "Type: " + selectedMetadata.getMimeType();

        tvSelectedFileInfo.setText(infoText);
        btnProcessFile.setEnabled(true);

        LogManager.getInstance().info("File selected: " + selectedMetadata.getDisplayName() + " (" + selectedMetadata.getFormattedSize() + ")");
    }

    private void startProcessing() {
        if (selectedMetadata == null) return;

        btnSelectFile.setEnabled(false);
        btnProcessFile.setEnabled(false);
        progressBar.setProgress(0);
        tvProgressPercent.setText("0%");
        tvProgressStatus.setText("Status: Processing " + selectedMetadata.getDisplayName() + "...");

        fileProcessor.processFileAsync(selectedMetadata, new FileProcessor.ProcessingCallback() {
            @Override
            public void onProgress(int percentStatus, String stepDescription) {
                runOnUiThread(() -> {
                    progressBar.setProgress(percentStatus);
                    tvProgressPercent.setText(percentStatus + "%");
                    tvProgressStatus.setText("Status: " + stepDescription);
                });
            }

            @Override
            public void onComplete(boolean success, String summaryMessage) {
                runOnUiThread(() -> {
                    btnSelectFile.setEnabled(true);
                    btnProcessFile.setEnabled(true);

                    if (success) {
                        tvProgressStatus.setText("Status: Processing completed successfully");
                        progressBar.setProgress(100);
                        tvProgressPercent.setText("100%");
                        Toast.makeText(MainActivity.this, "File processing complete!", Toast.LENGTH_SHORT).show();
                    } else {
                        tvProgressStatus.setText("Status: Failed - " + summaryMessage);
                        Toast.makeText(MainActivity.this, "Processing error encountered", Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    @Override
    public void onLogAdded(LogEntry entry) {
        runOnUiThread(() -> {
            logAdapter.addLog(entry);
            rvLogs.smoothScrollToPosition(logAdapter.getItemCount() - 1);
        });
    }

    @Override
    public void onLogsCleared() {
        runOnUiThread(() -> logAdapter.clear());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        LogManager.getInstance().removeListener(this);
        if (fileProcessor != null) {
            fileProcessor.shutdown();
        }
    }
}
