package com.example;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.util.Log;

/**
 * Utility to extract document metadata from local ContentProviders (DocumentsProvider)
 * adhering strictly to Data Minimization guidelines:
 * - Uses explicit column projections instead of null projections.
 * - Extracts only essential metadata fields required by the UI.
 * - Guards all logging with BuildConfig.DEBUG.
 */
public class DocumentMetadataReader {
    private static final String TAG = "DocumentMetadataReader";

    // Minimal explicit projection array for document metadata query
    private static final String[] METADATA_PROJECTION = new String[] {
            OpenableColumns.DISPLAY_NAME,
            OpenableColumns.SIZE,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            DocumentsContract.Document.COLUMN_FLAGS
    };

    public static DocumentMetadata extractMetadata(Context context, Uri uri) {
        if (context == null || uri == null) {
            return null;
        }

        ContentResolver resolver = context.getContentResolver();
        String displayName = null;
        long sizeBytes = -1;
        String mimeType = resolver.getType(uri);
        long lastModified = -1;
        int flags = 0;

        // Perform ContentResolver query with an explicit projection to comply with data minimization
        try (Cursor cursor = resolver.query(uri, METADATA_PROJECTION, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (nameIndex != -1 && !cursor.isNull(nameIndex)) {
                    displayName = cursor.getString(nameIndex);
                }

                int sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE);
                if (sizeIndex != -1 && !cursor.isNull(sizeIndex)) {
                    sizeBytes = cursor.getLong(sizeIndex);
                }

                int mimeIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE);
                if (mimeIndex != -1 && !cursor.isNull(mimeIndex)) {
                    String queriedMime = cursor.getString(mimeIndex);
                    if (queriedMime != null && !queriedMime.isEmpty()) {
                        mimeType = queriedMime;
                    }
                }

                int modifiedIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED);
                if (modifiedIndex != -1 && !cursor.isNull(modifiedIndex)) {
                    lastModified = cursor.getLong(modifiedIndex);
                }

                int flagsIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_FLAGS);
                if (flagsIndex != -1 && !cursor.isNull(flagsIndex)) {
                    flags = cursor.getInt(flagsIndex);
                }
            }
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error querying metadata for document", e);
            }
        }

        // Fallback for display name if missing in provider response
        if (displayName == null || displayName.trim().isEmpty()) {
            displayName = uri.getLastPathSegment();
            if (displayName == null) {
                displayName = "Document_" + System.currentTimeMillis();
            }
        }

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Extracted metadata successfully for: " + displayName);
        }

        return new DocumentMetadata(uri.toString(), displayName, sizeBytes, mimeType, lastModified, flags);
    }
}
