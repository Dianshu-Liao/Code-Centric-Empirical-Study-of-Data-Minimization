package com.example.fileimporter;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Reads and processes a single user-selected document (a content:// Uri obtained
 * from the Storage Access Framework) and reports progress / errors through a
 * callback. Intended to run off the main thread.
 *
 * Data-minimization notes:
 *  - The metadata query uses an EXPLICIT column projection (DISPLAY_NAME, SIZE),
 *    never a null projection that would return every available column.
 *  - Only the first metadata row is read (bounded result), and no selection is
 *    needed because the Uri already identifies exactly one document.
 *  - File bytes are streamed and counted only; contents are never copied,
 *    persisted, or logged.
 */
final class FileProcessor {

    interface Callback {
        void onLog(LogEntry.Level level, String message);

        void onComplete(long bytesProcessed);

        void onError(String message);
    }

    private static final int BUFFER_SIZE = 8 * 1024;

    private final ContentResolver resolver;

    FileProcessor(ContentResolver resolver) {
        this.resolver = resolver;
    }

    void process(Uri uri, Callback cb) {
        if (uri == null) {
            cb.onError("No file selected.");
            return;
        }

        String displayName = "selected file";
        long declaredSize = -1L;

        // Explicit projection: request ONLY the two metadata columns actually
        // used by this feature. Passing null here would return all columns and
        // violate column minimization.
        final String[] projection = new String[]{
                OpenableColumns.DISPLAY_NAME,
                OpenableColumns.SIZE
        };

        try (Cursor cursor = resolver.query(uri, projection, null, null, null)) {
            // The Uri targets a single document; we read at most one row.
            if (cursor != null && cursor.moveToFirst()) {
                int nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                int sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE);
                if (nameIdx != -1 && !cursor.isNull(nameIdx)) {
                    displayName = cursor.getString(nameIdx);
                }
                if (sizeIdx != -1 && !cursor.isNull(sizeIdx)) {
                    declaredSize = cursor.getLong(sizeIdx);
                }
            }
        } catch (Exception e) {
            cb.onLog(LogEntry.Level.ERROR, "Could not read file metadata.");
            SecureLog.error("Metadata query failed", e);
        }

        // Display name is shown on-screen only; it is NOT forwarded to SecureLog.
        cb.onLog(LogEntry.Level.INFO, "Importing: " + displayName);
        if (declaredSize >= 0) {
            cb.onLog(LogEntry.Level.INFO, "Declared size: " + declaredSize + " bytes");
        }
        SecureLog.progress("Import started");

        long total = 0L;
        int lastReportedPercent = -1;

        try (InputStream raw = resolver.openInputStream(uri)) {
            if (raw == null) {
                cb.onLog(LogEntry.Level.ERROR, "Unable to open file stream.");
                cb.onError("Unable to open the selected file.");
                return;
            }

            try (BufferedInputStream in = new BufferedInputStream(raw, BUFFER_SIZE)) {
                byte[] buffer = new byte[BUFFER_SIZE];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    total += read;

                    if (declaredSize > 0) {
                        int percent = (int) Math.min(100, (total * 100) / declaredSize);
                        if (percent != lastReportedPercent && percent % 10 == 0) {
                            lastReportedPercent = percent;
                            cb.onLog(LogEntry.Level.PROGRESS, "Processed " + percent + "%");
                            SecureLog.progress("Progress " + percent + "%");
                        }
                    } else if (total % (BUFFER_SIZE * 16L) == 0) {
                        cb.onLog(LogEntry.Level.PROGRESS, "Processed " + total + " bytes");
                    }
                }
            }
        } catch (IOException e) {
            cb.onLog(LogEntry.Level.ERROR, "I/O error while processing file.");
            SecureLog.error("Processing I/O error", e);
            cb.onError("Processing failed due to an I/O error.");
            return;
        } catch (SecurityException e) {
            cb.onLog(LogEntry.Level.ERROR, "Access to the file was denied.");
            SecureLog.error("Processing security error", e);
            cb.onError("Access to the selected file was denied.");
            return;
        }

        cb.onLog(LogEntry.Level.INFO, "Finished. Total bytes read: " + total);
        SecureLog.progress("Import finished");
        cb.onComplete(total);
    }
}
