package com.example.documentlister;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;

/**
 * Reads a minimal, explicitly-scoped metadata projection for a single
 * user-selected document URI.
 *
 * Data-minimization compliance:
 *  - EXPLICIT PROJECTION: the ContentResolver query requests only the four
 *    columns actually rendered (display name, size, last modified, mime type)
 *    instead of passing {@code null}, which would return every available column.
 *  - BOUNDED RESULT: a single content URI naturally yields at most one row; the
 *    cursor is read once and immediately closed, so no full-table scan occurs.
 *  - No selection over multiple rows is needed because each document URI already
 *    identifies exactly one item; where a broader system ContentProvider is used
 *    elsewhere, callers must add selection clauses and LIMIT/pagination.
 */
final class DocumentMetadataReader {

    // Column whitelist: the ONLY metadata fields this feature needs.
    private static final String[] PROJECTION = new String[] {
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            DocumentsContract.Document.COLUMN_MIME_TYPE
    };

    private DocumentMetadataReader() {
        // no instances
    }

    /**
     * @return a populated {@link DocumentItem}, or {@code null} if the metadata
     *         could not be read for the given URI.
     */
    static DocumentItem read(ContentResolver resolver, Uri documentUri) {
        // Explicit projection + no unbounded selection; cursor closed via try-with-resources.
        try (Cursor cursor = resolver.query(
                documentUri,
                PROJECTION,
                /* selection */ null,
                /* selectionArgs */ null,
                /* sortOrder */ null)) {

            if (cursor == null || !cursor.moveToFirst()) {
                return null;
            }

            String displayName = getString(cursor, DocumentsContract.Document.COLUMN_DISPLAY_NAME);
            long size = getLong(cursor, DocumentsContract.Document.COLUMN_SIZE, -1L);
            long lastModified = getLong(cursor, DocumentsContract.Document.COLUMN_LAST_MODIFIED, -1L);
            String mimeType = getString(cursor, DocumentsContract.Document.COLUMN_MIME_TYPE);

            if (displayName == null) {
                displayName = documentUri.getLastPathSegment();
            }

            return new DocumentItem(displayName, size, lastModified, mimeType);
        } catch (SecurityException | IllegalArgumentException e) {
            // Do not log the URI (it can reveal the file name / user PII).
            Logger.w("Unable to read metadata for a selected document.");
            return null;
        }
    }

    private static String getString(Cursor cursor, String column) {
        int index = cursor.getColumnIndex(column);
        if (index == -1 || cursor.isNull(index)) {
            return null;
        }
        return cursor.getString(index);
    }

    private static long getLong(Cursor cursor, String column, long fallback) {
        int index = cursor.getColumnIndex(column);
        if (index == -1 || cursor.isNull(index)) {
            return fallback;
        }
        return cursor.getLong(index);
    }
}
