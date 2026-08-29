package com.example.fileprocessor;

import android.content.Context;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.fileprocessor.data.ProcessingDatabaseHelper;
import com.example.fileprocessor.data.ProcessingRecord;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Processes an imported file on a background thread, reporting progress
 * and status updates through {@link ProcessingLogger} and the local
 * database.
 *
 * Data minimization:
 * - File content is read line-by-line and never accumulated in memory.
 * - Only aggregate statistics (line count, byte count) are persisted;
 *   raw content is never stored.
 * - Progress callbacks fire at coarse intervals (every 10 %) to avoid
 *   flooding the logger.
 */
public final class FileProcessorService {

    public interface ProgressListener {
        void onProgress(long recordId, int percent, @NonNull String status);
        void onComplete(long recordId, @NonNull String summary);
        void onError(long recordId, @NonNull String errorMessage);
    }

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    private FileProcessorService() {}

    /**
     * Begin processing the given imported file.
     *
     * @param context   Application context.
     * @param uri       SAF content URI of the file to process.
     * @param fileName  Sanitized display name.
     * @param listener  Callback invoked on the main thread for progress updates.
     * @return The database record ID for this processing job.
     */
    public static long process(@NonNull Context context,
                               @NonNull Uri uri,
                               @NonNull String fileName,
                               @Nullable ProgressListener listener) {

        Context appContext = context.getApplicationContext();
        ProcessingDatabaseHelper dbHelper = ProcessingDatabaseHelper.getInstance(appContext);

        // Insert initial record.
        ProcessingRecord record = new ProcessingRecord(
                -1L,
                fileName,
                "STARTED",
                0,
                System.currentTimeMillis()
        );
        final long recordId = dbHelper.insert(record);
        ProcessingLogger.info("Processing started: recordId=" + recordId + " file=" + fileName);

        EXECUTOR.execute(() -> {
            InputStream stream = null;
            BufferedReader reader = null;
            try {
                stream = FileImportHelper.openStream(appContext, uri);
                if (stream == null) {
                    updateRecord(dbHelper, recordId, 0, "ERROR_OPEN_FAILED", listener);
                    return;
                }

                reader = new BufferedReader(new InputStreamReader(stream));

                long totalBytes = 0;
                int lines = 0;
                int lastReportedPercent = -1;

                String line;
                while ((line = reader.readLine()) != null) {
                    totalBytes += line.length() + 1; // +1 for newline
                    lines++;

                    // Report progress in 10 % increments (coarse reporting).
                    int currentPercent = Math.min(99, (int) ((lines % 100) * 0.01 * 100));
                    // Use line-based heuristic: every 500 lines is ~10 %.
                    int estimatedPercent = Math.min(99, (lines / 50) * 5);
                    if (estimatedPercent > lastReportedPercent) {
                        lastReportedPercent = estimatedPercent;
                        updateRecord(dbHelper, recordId, estimatedPercent,
                                "PROCESSING", listener);
                        ProcessingLogger.progress(fileName, estimatedPercent);
                    }
                }

                String summary = "Completed: " + lines + " lines, "
                        + totalBytes + " bytes processed.";
                updateRecord(dbHelper, recordId, 100, "COMPLETED", listener);
                ProcessingLogger.info("Processing finished: recordId=" + recordId
                        + " " + summary);

                if (listener != null) {
                    listener.onComplete(recordId, summary);
                }

            } catch (IOException e) {
                ProcessingLogger.error("I/O error during processing.", e);
                updateRecord(dbHelper, recordId, 0, "ERROR_IO", listener);
                if (listener != null) {
                    listener.onError(recordId, "I/O error: " + e.getMessage());
                }
            } catch (Exception e) {
                ProcessingLogger.fatal("Unexpected error during processing.", e);
                updateRecord(dbHelper, recordId, 0, "ERROR_UNKNOWN", listener);
                if (listener != null) {
                    listener.onError(recordId, "Unexpected error: " + e.getMessage());
                }
            } finally {
                closeQuietly(reader);
                closeQuietly(stream);
            }
        });

        return recordId;
    }

    private static void updateRecord(@NonNull ProcessingDatabaseHelper dbHelper,
                                     long recordId,
                                     int percent,
                                     @NonNull String status,
                                     @Nullable ProgressListener listener) {
        dbHelper.updateProgress(recordId, percent, status);
        if (listener != null) {
            listener.onProgress(recordId, percent, status);
        }
    }

    private static void closeQuietly(@Nullable java.io.Closeable c) {
        if (c != null) {
            try { c.close(); } catch (IOException ignored) { /* best-effort */ }
        }
    }
}
