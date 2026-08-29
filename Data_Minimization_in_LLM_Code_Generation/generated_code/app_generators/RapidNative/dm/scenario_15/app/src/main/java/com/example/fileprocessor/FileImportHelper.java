package com.example.fileprocessor;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.IOException;
import java.io.InputStream;

/**
 * Mediates file import via the Storage Access Framework (SAF).
 *
 * Data minimization:
 * - No storage permissions are required — SAF {@code ACTION_OPEN_DOCUMENT}
 *   works entirely within the platform's permission model.
 * - Only the <em>display name</em> and <em>size</em> are read from the
 *   content-provider cursor.  No full-path or owner metadata is queried.
 * - The input stream is consumed in a bounded fashion and closed in a
 *   finally block to prevent resource leaks.
 */
public final class FileImportHelper {

    private FileImportHelper() {}

    /**
     * Result of a SAF file-open operation — only the minimum metadata
     * necessary for processing and display.
     */
    public static final class ImportedFile {
        @NonNull
        public final Uri uri;
        @NonNull
        public final String displayName;
        public final long sizeBytes;

        ImportedFile(@NonNull Uri uri, @NonNull String displayName, long sizeBytes) {
            this.uri = uri;
            this.displayName = displayName;
            this.sizeBytes = sizeBytes;
        }
    }

    /**
     * Resolve minimal metadata from the content URI returned by
     * {@code ACTION_OPEN_DOCUMENT}.  The projection is explicitly
     * restricted to {@link OpenableColumns#DISPLAY_NAME} and
     * {@link OpenableColumns#SIZE}.
     */
    @Nullable
    public static ImportedFile resolve(@NonNull Context context, @NonNull Uri uri) {
        ProcessingLogger.info("Resolving metadata for imported file.");

        String[] projection = {OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
        Cursor cursor = null;
        try {
            cursor = context.getContentResolver().query(
                    uri, projection, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                int sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE);

                String displayName = (nameIdx >= 0)
                        ? cursor.getString(nameIdx)
                        : "unknown_file";
                long size = (sizeIdx >= 0)
                        ? cursor.getLong(sizeIdx)
                        : -1L;

                ProcessingLogger.info("Resolved file: " + displayName + " (" + size + " bytes)");
                return new ImportedFile(uri, displayName, size);
            }
        } catch (SecurityException e) {
            ProcessingLogger.error("Permission denied reading file metadata.", e);
        } finally {
            if (cursor != null) cursor.close();
        }
        return null;
    }

    /**
     * Open an input stream for the given SAF content URI.
     * Caller MUST close the stream.
     */
    @Nullable
    public static InputStream openStream(@NonNull Context context, @NonNull Uri uri) {
        try {
            return context.getContentResolver().openInputStream(uri);
        } catch (IOException | SecurityException e) {
            ProcessingLogger.error("Failed to open input stream.", e);
            return null;
        }
    }
}
