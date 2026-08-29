package com.example;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FileProcessorManager {

    public interface ProcessorCallback {
        void onLogAdded(LogEntry logEntry);
        void onProgressUpdate(int currentFileIndex, int totalFiles, int progressPercent, String currentFileName);
        void onCompleted(int totalSuccess, int totalErrors, boolean isCancelled);
    }

    private final Context context;
    private final ExecutorService executorService;
    private final Handler mainHandler;
    private volatile boolean isCancelled = false;

    public FileProcessorManager(Context context) {
        this.context = context.getApplicationContext();
        this.executorService = Executors.newSingleThreadExecutor();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public void cancel() {
        isCancelled = true;
    }

    public boolean isCancelled() {
        return isCancelled;
    }

    public void processUris(List<Uri> uris, ProcessorCallback callback) {
        isCancelled = false;
        executorService.execute(() -> {
            int total = uris.size();
            int successCount = 0;
            int errorCount = 0;

            postLog(callback, new LogEntry(LogLevel.INFO, "Starting file import job. Total files: " + total));

            for (int i = 0; i < total; i++) {
                if (isCancelled) {
                    postLog(callback, new LogEntry(LogLevel.WARNING, "Import job cancelled by user at file " + (i + 1) + " of " + total));
                    break;
                }

                Uri uri = uris.get(i);
                FileMetadata metadata = FileUtil.getFileMetadata(context, uri);
                String fileName = metadata.getName();

                postLog(callback, new LogEntry(LogLevel.INFO, "Processing file [" + (i + 1) + "/" + total + "]: " + fileName,
                        "Type: " + metadata.getMimeType() + " | Size: " + FileUtil.formatFileSize(metadata.getSize())));

                updateProgress(callback, i, total, 0, fileName);

                boolean success = processSingleUri(uri, metadata, callback, i, total);

                if (success) {
                    successCount++;
                    postLog(callback, new LogEntry(LogLevel.SUCCESS, "Successfully processed " + fileName));
                } else {
                    errorCount++;
                    postLog(callback, new LogEntry(LogLevel.ERROR, "Failed to process " + fileName, "Error occurred during file parsing or read stream"));
                }

                updateProgress(callback, i + 1, total, 100, fileName);
            }

            final int finalSuccess = successCount;
            final int finalErrors = errorCount;
            final boolean finalCancelled = isCancelled;

            if (!finalCancelled) {
                postLog(callback, new LogEntry(LogLevel.INFO, "Completed processing. Success: " + finalSuccess + ", Errors: " + finalErrors));
            }

            mainHandler.post(() -> callback.onCompleted(finalSuccess, finalErrors, finalCancelled));
        });
    }

    public void processDemoBatch(ProcessorCallback callback) {
        isCancelled = false;
        executorService.execute(() -> {
            List<String> demoFiles = new ArrayList<>();
            demoFiles.add("user_contacts_2026.csv");
            demoFiles.add("sales_report_q2.pdf");
            demoFiles.add("corrupted_database_backup.db");
            demoFiles.add("analytics_logs.json");
            demoFiles.add("unsupported_format_image.raw");
            demoFiles.add("project_config.xml");

            int total = demoFiles.size();
            int successCount = 0;
            int errorCount = 0;

            postLog(callback, new LogEntry(LogLevel.INFO, "Starting Demo Import Mode with " + total + " simulated local files."));

            for (int i = 0; i < total; i++) {
                if (isCancelled) {
                    postLog(callback, new LogEntry(LogLevel.WARNING, "Demo Import cancelled by user at step " + (i + 1)));
                    break;
                }

                String fileName = demoFiles.get(i);
                postLog(callback, new LogEntry(LogLevel.INFO, "Inspecting simulated file [" + (i + 1) + "/" + total + "]: " + fileName));

                // Simulate reading in chunks
                for (int pct = 0; pct <= 100; pct += 25) {
                    if (isCancelled) break;
                    updateProgress(callback, i, total, pct, fileName);
                    try {
                        Thread.sleep(120);
                    } catch (InterruptedException ignored) {}
                }

                if (isCancelled) break;

                // Simulate errors for specific files
                if (fileName.contains("corrupted") || fileName.endsWith(".db")) {
                    errorCount++;
                    postLog(callback, new LogEntry(LogLevel.ERROR, "Import Error: " + fileName, "Header check failed: Magic bytes mismatch [0x0000]"));
                } else if (fileName.contains("unsupported") || fileName.endsWith(".raw")) {
                    errorCount++;
                    postLog(callback, new LogEntry(LogLevel.WARNING, "Import Warning: " + fileName + " - Unsupported format. Skipped processing."));
                } else {
                    successCount++;
                    postLog(callback, new LogEntry(LogLevel.SUCCESS, "Imported " + fileName + " successfully into local storage."));
                }
            }

            final int finalSuccess = successCount;
            final int finalErrors = errorCount;
            final boolean finalCancelled = isCancelled;

            if (!finalCancelled) {
                postLog(callback, new LogEntry(LogLevel.INFO, "Demo Import completed. Succeeded: " + finalSuccess + ", Errors/Warnings: " + finalErrors));
            }

            mainHandler.post(() -> callback.onCompleted(finalSuccess, finalErrors, finalCancelled));
        });
    }

    private boolean processSingleUri(Uri uri, FileMetadata metadata, ProcessorCallback callback, int index, int total) {
        try (InputStream inputStream = context.getContentResolver().openInputStream(uri)) {
            if (inputStream == null) {
                postLog(callback, new LogEntry(LogLevel.ERROR, "Unable to open input stream for " + metadata.getName()));
                return false;
            }

            byte[] buffer = new byte[8192];
            long totalRead = 0;
            int bytesRead;
            long fileSize = metadata.getSize();

            while ((bytesRead = inputStream.read(buffer)) != -1) {
                if (isCancelled) {
                    return false;
                }
                totalRead += bytesRead;
                int percent = (fileSize > 0) ? (int) ((totalRead * 100) / fileSize) : 50;
                updateProgress(callback, index, total, percent, metadata.getName());

                // Small delay to simulate processing overhead so user can observe progress
                try {
                    Thread.sleep(15);
                } catch (InterruptedException ignored) {}
            }

            return true;
        } catch (Exception e) {
            postLog(callback, new LogEntry(LogLevel.ERROR, "Exception reading " + metadata.getName(), e.getMessage()));
            return false;
        }
    }

    private void postLog(ProcessorCallback callback, LogEntry entry) {
        mainHandler.post(() -> callback.onLogAdded(entry));
    }

    private void updateProgress(ProcessorCallback callback, int fileIndex, int totalFiles, int progressPercent, String fileName) {
        mainHandler.post(() -> callback.onProgressUpdate(fileIndex, totalFiles, progressPercent, fileName));
    }
}
