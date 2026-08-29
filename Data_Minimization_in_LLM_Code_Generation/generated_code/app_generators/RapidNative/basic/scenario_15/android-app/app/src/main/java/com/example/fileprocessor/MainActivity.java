package com.example.fileprocessor;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.provider.Settings;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity
        implements FileProcessorTask.OnProcessingListener {

    private static final int BATCH_SIZE = 5;

    private Button selectFileButton;
    private Button clearLogsButton;
    private Button cancelButton;
    private TextView statusText;
    private ProgressBar overallProgressBar;
    private RecyclerView logRecyclerView;
    private LogAdapter logAdapter;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private FileProcessorTask currentTask;
    private int pendingLogs = 0;

    private final ActivityResultLauncher<Intent> filePickerLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                            Uri uri = result.getData().getData();
                            if (uri != null) {
                                handleSelectedFile(uri);
                            }
                        }
                    });

    private final ActivityResultLauncher<Intent> storagePermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            if (Environment.isExternalStorageManager()) {
                                openFilePicker();
                            } else {
                                Toast.makeText(this,
                                        "Storage permission is required to access files.",
                                        Toast.LENGTH_LONG).show();
                            }
                        }
                    });

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        selectFileButton = findViewById(R.id.select_file_button);
        clearLogsButton = findViewById(R.id.clear_logs_button);
        cancelButton = findViewById(R.id.cancel_button);
        statusText = findViewById(R.id.status_text);
        overallProgressBar = findViewById(R.id.overall_progress);
        logRecyclerView = findViewById(R.id.log_recycler);

        logAdapter = new LogAdapter();
        logRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        logRecyclerView.setAdapter(logAdapter);

        selectFileButton.setOnClickListener(v -> checkPermissionAndPickFile());
        clearLogsButton.setOnClickListener(v -> clearLogs());
        cancelButton.setOnClickListener(v -> cancelProcessing());

        setProcessingUiEnabled(false);

        logAdapter.addEntry(new LogEntry("App started. Ready to process files.",
                LogEntry.Level.INFO));
    }

    private void checkPermissionAndPickFile() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (Environment.isExternalStorageManager()) {
                openFilePicker();
            } else {
                try {
                    Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                    intent.setData(Uri.parse("package:" + getPackageName()));
                    storagePermissionLauncher.launch(intent);
                } catch (Exception e) {
                    openFilePicker();
                }
            }
        } else {
            openFilePicker();
        }
    }

    private void openFilePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        String[] mimeTypes = {
                "text/plain",
                "text/csv",
                "application/json",
                "text/xml",
                "application/octet-stream"
        };
        intent.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes);
        filePickerLauncher.launch(intent);
    }

    private void handleSelectedFile(Uri uri) {
        String fileName = queryFileName(uri);
        long fileSize = queryFileSize(uri);

        logAdapter.addEntry(new LogEntry("File selected: " + fileName, LogEntry.Level.INFO));
        logAdapter.addEntry(new LogEntry(
                String.format(Locale.US, "URI: %s", uri.toString()),
                LogEntry.Level.INFO));

        setProcessingUiEnabled(true);
        overallProgressBar.setProgress(0);
        statusText.setText("Processing…");

        currentTask = new FileProcessorTask(this, uri, fileName, fileSize, this);
        executor.execute(currentTask);
    }

    private String queryFileName(Uri uri) {
        String name = "unknown";
        Cursor cursor = getContentResolver().query(uri, null, null, null, null);
        if (cursor != null) {
            int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
            if (nameIndex >= 0 && cursor.moveToFirst()) {
                name = cursor.getString(nameIndex);
            }
            cursor.close();
        }
        if ("unknown".equals(name)) {
            String path = uri.getLastPathSegment();
            if (path != null) {
                name = path.substring(path.lastIndexOf('/') + 1);
            }
        }
        return name;
    }

    private long queryFileSize(Uri uri) {
        long size = -1;
        Cursor cursor = getContentResolver().query(uri, null, null, null, null);
        if (cursor != null) {
            int sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE);
            if (sizeIndex >= 0 && cursor.moveToFirst()) {
                size = cursor.getLong(sizeIndex);
            }
            cursor.close();
        }
        return size;
    }

    @Override
    public void onLogEntry(LogEntry entry) {
        pendingLogs++;
        mainHandler.post(() -> {
            logAdapter.addEntry(entry);

            if (entry.hasProgress()) {
                overallProgressBar.setProgress(entry.getProgress());
            }

            if (--pendingLogs <= 0) {
                logRecyclerView.smoothScrollToPosition(logAdapter.getItemCount() - 1);
            }
        });
    }

    @Override
    public void onProcessingComplete(FileProcessorTask.ProcessingResult result) {
        mainHandler.post(() -> {
            setProcessingUiEnabled(false);
            currentTask = null;

            String summary = String.format(Locale.US,
                    "Done: %s — %,d lines (%d non-empty) in %s",
                    result.fileName,
                    result.totalLines,
                    result.nonEmptyLines,
                    formatDuration(result.elapsedMs));
            statusText.setText(summary);
            overallProgressBar.setProgress(100);

            showResultDialog(result);
        });
    }

    private void showResultDialog(FileProcessorTask.ProcessingResult result) {
        StringBuilder sb = new StringBuilder();
        sb.append("File: ").append(result.fileName).append("\n");
        sb.append("Size: ").append(formatBytes(result.fileSizeBytes)).append("\n");
        sb.append("Total lines: ").append(String.format("%,d", result.totalLines)).append("\n");
        sb.append("Non-empty lines: ").append(String.format("%,d", result.nonEmptyLines)).append("\n");
        sb.append("Empty lines: ").append(String.format("%,d", result.emptyLines)).append("\n");
        if (result.checksum != null && !result.checksum.isEmpty()) {
            sb.append("SHA-256: ").append(result.checksum.substring(0, 16)).append("…\n");
        }
        sb.append("Time: ").append(formatDuration(result.elapsedMs));

        new AlertDialog.Builder(this)
                .setTitle("Processing Complete")
                .setMessage(sb.toString())
                .setPositiveButton("OK", null)
                .show();
    }

    private void cancelProcessing() {
        if (currentTask != null) {
            currentTask.cancel();
            Toast.makeText(this, "Cancelling…", Toast.LENGTH_SHORT).show();
        }
    }

    private void clearLogs() {
        logAdapter.clear();
        statusText.setText("Logs cleared. Select a file to begin.");
        overallProgressBar.setProgress(0);
    }

    private void setProcessingUiEnabled(boolean processing) {
        selectFileButton.setEnabled(!processing);
        cancelButton.setEnabled(processing);
        if (!processing) {
            overallProgressBar.setProgress(0);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (currentTask != null) {
            currentTask.cancel();
        }
        executor.shutdownNow();
    }

    private String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        int exp = (int) (Math.log(bytes) / Math.log(1024));
        String pre = "KMGTPE".charAt(exp - 1) + "";
        return String.format(Locale.US, "%.1f %sB", bytes / Math.pow(1024, exp), pre);
    }

    private String formatDuration(long ms) {
        if (ms < 1000) return ms + " ms";
        double seconds = ms / 1000.0;
        if (seconds < 60) return String.format(Locale.US, "%.1f s", seconds);
        int minutes = (int) (seconds / 60);
        int secs = (int) (seconds % 60);
        return String.format(Locale.US, "%dm %ds", minutes, secs);
    }
}
