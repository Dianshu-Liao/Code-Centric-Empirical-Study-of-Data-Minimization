package com.example.scenario15;

import android.content.ContentResolver;
import android.net.Uri;

import androidx.annotation.NonNull;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FileImportProcessor {

    public interface Callback {
        void onStarted();

        void onProgress(int progressPercent, long processedBytes, long totalBytes);

        void onCompleted(long processedBytes);

        void onError(@NonNull String userMessage);
    }

    private final ExecutorService executorService = Executors.newSingleThreadExecutor();

    public void process(@NonNull ContentResolver resolver,
                        @NonNull Uri uri,
                        long totalBytes,
                        @NonNull Callback callback) {
        executorService.execute(() -> {
            callback.onStarted();
            long processedBytes = 0L;
            int lastProgress = -1;

            try (InputStream in = resolver.openInputStream(uri)) {
                if (in == null) {
                    callback.onError("Failed to open file stream.");
                    return;
                }
                try (BufferedInputStream bufferedInputStream = new BufferedInputStream(in)) {
                    byte[] buffer = new byte[8 * 1024];
                    int read;
                    while ((read = bufferedInputStream.read(buffer)) != -1) {
                        processedBytes += read;
                        int progress = calculateProgress(processedBytes, totalBytes);
                        if (progress != lastProgress) {
                            lastProgress = progress;
                            callback.onProgress(progress, processedBytes, totalBytes);
                        }
                    }
                }
                callback.onCompleted(processedBytes);
            } catch (IOException e) {
                SafeLogger.error("File read failed", e);
                callback.onError("File processing failed due to I/O error.");
            } catch (Exception e) {
                SafeLogger.error("Unexpected processing error", e);
                callback.onError("File processing failed due to unexpected error.");
            }
        });
    }

    private int calculateProgress(long processedBytes, long totalBytes) {
        if (totalBytes <= 0L) {
            return -1;
        }
        long progressLong = processedBytes * 100L / totalBytes;
        if (progressLong < 0L) {
            return 0;
        }
        if (progressLong > 100L) {
            return 100;
        }
        return (int) progressLong;
    }
}
