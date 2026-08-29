package com.example.documentlister;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.text.format.Formatter;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Helper methods for reading document metadata from a content Uri
 * and formatting values for display.
 */
public final class FileUtils {

    private FileUtils() {
        // No instances.
    }

    /**
     * Reads the metadata (display name, size, mime type, last modified)
     * for the document located at the given content Uri.
     */
    public static DocumentInfo readDocumentInfo(ContentResolver resolver, Uri uri) {
        String displayName = null;
        long size = -1;
        long lastModified = -1;

        String[] projection = new String[]{
                OpenableColumns.DISPLAY_NAME,
                OpenableColumns.SIZE,
                "last_modified"
        };

        try (Cursor cursor = resolver.query(uri, projection, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (nameIndex != -1 && !cursor.isNull(nameIndex)) {
                    displayName = cursor.getString(nameIndex);
                }

                int sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE);
                if (sizeIndex != -1 && !cursor.isNull(sizeIndex)) {
                    size = cursor.getLong(sizeIndex);
                }

                int modifiedIndex = cursor.getColumnIndex("last_modified");
                if (modifiedIndex != -1 && !cursor.isNull(modifiedIndex)) {
                    lastModified = cursor.getLong(modifiedIndex);
                }
            }
        } catch (Exception ignored) {
            // Fall back to whatever values we managed to read.
        }

        if (displayName == null) {
            displayName = uri.getLastPathSegment();
        }

        String mimeType = resolver.getType(uri);
        if (mimeType == null) {
            mimeType = "unknown";
        }

        return new DocumentInfo(uri, displayName, size, mimeType, lastModified);
    }

    /** Formats a byte count into a human readable string (e.g. "1.2 MB"). */
    public static String formatSize(android.content.Context context, long sizeInBytes) {
        if (sizeInBytes < 0) {
            return "Unknown size";
        }
        return Formatter.formatFileSize(context, sizeInBytes);
    }

    /** Formats an epoch millis timestamp into a readable date string. */
    public static String formatDate(long epochMillis) {
        if (epochMillis <= 0) {
            return "Unknown date";
        }
        SimpleDateFormat sdf =
                new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault());
        return sdf.format(new Date(epochMillis));
    }
}
