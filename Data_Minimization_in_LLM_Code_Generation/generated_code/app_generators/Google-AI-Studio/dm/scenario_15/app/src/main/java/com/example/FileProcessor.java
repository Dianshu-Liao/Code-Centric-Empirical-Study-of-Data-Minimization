package com.example;

import android.content.ContentResolver;
import android.net.Uri;

import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Processor component that imports streams safely, logging granular progress
 * and catching error conditions in strict compliance with Data Minimization standards.
 */
public class FileProcessor {

    public interface ProcessingCallback {
        void onProgress(int percentStatus, String stepDescription);
        void onComplete(boolean success, String summaryMessage);
    }

    private final ContentResolver contentResolver;
    private final ExecutorService executor;

    public FileProcessor(ContentResolver contentResolver) {
        this.contentResolver = contentResolver;
        this.executor = Executors.newSingleThreadExecutor();
    }

    public void processFileAsync(FileMetadata metadata, ProcessingCallback callback) {
        if (metadata == null || metadata.getUri() == null) {
            LogManager.getInstance().error("Process abort: Target file metadata or URI is null");
            if (callback != null) {
                callback.onComplete(false, "Invalid file target");
            }
            return;
        }

        executor.execute(() -> {
            LogManager.getInstance().info("Initiating local file stream import for: " + metadata.getDisplayName());
            LogManager.getInstance().info("Declared File Size: " + metadata.getFormattedSize() + " | MIME: " + metadata.getMimeType());

            Uri uri = metadata.getUri();
            long totalBytes = metadata.getSizeBytes();
            long readBytes = 0;
            int lastLoggedPercent = -1;

            try (InputStream inputStream = contentResolver.openInputStream(uri)) {
                if (inputStream == null) {
                    String errorMsg = "Failed to open ContentResolver InputStream for file: " + metadata.getDisplayName();
                    LogManager.getInstance().error(errorMsg);
                    notifyComplete(callback, false, errorMsg);
                    return;
                }

                if (totalBytes <= 0) {
                    LogManager.getInstance().warning("Stream warning: File reported size is 0 bytes or unknown.");
                }

                // Buffer size bounded to 4KB chunks for memory minimization
                byte[] buffer = new byte[4096];
                int bytesRead;
                int chunkCount = 0;
                long totalCharacters = 0;
                long totalNumericBytes = 0;

                LogManager.getInstance().progress("Processing stream buffer chunks...");

                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    readBytes += bytesRead;
                    chunkCount++;

                    // Simulate lightweight line/character validation on buffer content
                    for (int i = 0; i < bytesRead; i++) {
                        byte b = buffer[i];
                        if (b >= 32 && b <= 126) {
                            totalCharacters++;
                        }
                        if (b >= '0' && b <= '9') {
                            totalNumericBytes++;
                        }
                    }

                    // Calculate progress percentage
                    int percent = (totalBytes > 0)
                            ? Math.min(100, (int) ((readBytes * 100) / totalBytes))
                            : Math.min(99, chunkCount * 5);

                    if (percent != lastLoggedPercent && percent % 10 == 0) {
                        lastLoggedPercent = percent;
                        String progressMsg = String.format(java.util.Locale.US,
                                "Processed %d KB / %d KB (%d%%)",
                                readBytes / 1024,
                                totalBytes > 0 ? totalBytes / 1024 : 0,
                                percent);
                        LogManager.getInstance().progress(progressMsg);
                        notifyProgress(callback, percent, progressMsg);
                    }

                    // Simulated processing delay for realistic progress visualization
                    Thread.sleep(15);
                }

                if (readBytes == 0) {
                    String errEmpty = "File processing error: File is completely empty (0 bytes read)";
                    LogManager.getInstance().error(errEmpty);
                    notifyComplete(callback, false, errEmpty);
                    return;
                }

                // Final summary calculation
                String successSummary = String.format(java.util.Locale.US,
                        "Successfully processed %s (%d chunks, %d readable chars, %d numeric bytes)",
                        metadata.getDisplayName(), chunkCount, totalCharacters, totalNumericBytes);

                LogManager.getInstance().info(successSummary);
                notifyProgress(callback, 100, "Processing complete");
                notifyComplete(callback, true, successSummary);

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                String errMsg = "Processing canceled or interrupted";
                LogManager.getInstance().error(errMsg);
                notifyComplete(callback, false, errMsg);
            } catch (Exception e) {
                String errDetail = "IO Processing error: " + (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName());
                LogManager.getInstance().error(errDetail);
                notifyComplete(callback, false, errDetail);
            }
        });
    }

    private void notifyProgress(ProcessingCallback callback, int percent, String step) {
        if (callback != null) {
            callback.onProgress(percent, step);
        }
    }

    private void notifyComplete(ProcessingCallback callback, boolean success, String msg) {
        if (callback != null) {
            callback.onComplete(success, msg);
        }
    }

    public void shutdown() {
        if (executor != null && !executor.isShutdown()) {
            executor.shutdownNow();
        }
    }
}
