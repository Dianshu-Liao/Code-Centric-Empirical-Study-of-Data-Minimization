package com.example.fileimportlogger;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;
import android.provider.OpenableColumns;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

public class FileProcessor {
    public interface Callback {
        void onProgress(int current, int total, String message);

        void onError(int current, int total, String message, Throwable throwable);

        void onCompleted(int successCount, int errorCount);
    }

    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final AtomicBoolean busy = new AtomicBoolean(false);

    public boolean isBusy() {
        return busy.get();
    }

    public void processFiles(Context context, List<Uri> uris, Callback callback) {
        if (uris == null || uris.isEmpty()) {
            callback.onCompleted(0, 0);
            return;
        }
        if (!busy.compareAndSet(false, true)) {
            callback.onError(0, uris.size(), "Processor is already running.", null);
            return;
        }

        executorService.execute(() -> {
            int successCount = 0;
            int errorCount = 0;
            ContentResolver resolver = context.getContentResolver();
            int total = uris.size();

            for (int i = 0; i < total; i++) {
                int current = i + 1;
                Uri uri = uris.get(i);
                String displayName = resolveDisplayName(resolver, uri);

                callback.onProgress(
                        current,
                        total,
                        String.format(Locale.getDefault(), "Importing %s...", displayName)
                );

                try {
                    ProcessResult result = inspectTextFile(resolver, uri);
                    successCount++;
                    callback.onProgress(
                            current,
                            total,
                            String.format(
                                    Locale.getDefault(),
                                    "Done %s (lines=%d, chars=%d)",
                                    displayName,
                                    result.lineCount,
                                    result.charCount
                            )
                    );
                } catch (Exception e) {
                    errorCount++;
                    callback.onError(
                            current,
                            total,
                            String.format(
                                    Locale.getDefault(),
                                    "Failed %s: %s",
                                    displayName,
                                    e.getMessage() == null ? "Unknown error" : e.getMessage()
                            ),
                            e
                    );
                }
            }

            busy.set(false);
            callback.onCompleted(successCount, errorCount);
        });
    }

    public void shutdown() {
        executorService.shutdownNow();
    }

    private ProcessResult inspectTextFile(ContentResolver resolver, Uri uri) throws IOException {
        try (InputStream inputStream = resolver.openInputStream(uri)) {
            if (inputStream == null) {
                throw new IOException("Cannot open file stream.");
            }
            int lineCount = 0;
            int charCount = 0;
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    lineCount++;
                    charCount += line.length();
                }
            }
            return new ProcessResult(lineCount, charCount);
        }
    }

    private String resolveDisplayName(ContentResolver resolver, Uri uri) {
        String fallback = uri.getLastPathSegment() == null ? uri.toString() : uri.getLastPathSegment();
        try (android.database.Cursor cursor = resolver.query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (nameIndex >= 0) {
                    String displayName = cursor.getString(nameIndex);
                    if (displayName != null && !displayName.trim().isEmpty()) {
                        return displayName;
                    }
                }
            }
        } catch (Exception ignored) {
            // Ignore metadata failures and keep fallback.
        }
        return fallback;
    }

    private static final class ProcessResult {
        private final int lineCount;
        private final int charCount;

        private ProcessResult(int lineCount, int charCount) {
            this.lineCount = lineCount;
            this.charCount = charCount;
        }
    }
}
