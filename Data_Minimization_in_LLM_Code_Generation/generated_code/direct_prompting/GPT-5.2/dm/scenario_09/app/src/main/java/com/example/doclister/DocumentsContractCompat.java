package com.example.doclister;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;

import androidx.annotation.NonNull;

/**
 * Minimal helper to read last modified when available.
 * Uses explicit projection to minimize data access.
 */
public final class DocumentsContractCompat {
    private DocumentsContractCompat() {}

    public static long getLastModified(@NonNull ContentResolver cr, @NonNull Uri uri) {
        // If it's a document URI, query document metadata; otherwise best-effort return -1.
        if (!DocumentsContract.isDocumentUri(null, uri)) {
            // Some providers still expose COLUMN_LAST_MODIFIED; try query anyway.
        }

        String[] projection = new String[]{DocumentsContract.Document.COLUMN_LAST_MODIFIED};
        try (Cursor c = cr.query(uri, projection, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED);
                if (idx >= 0 && !c.isNull(idx)) return c.getLong(idx);
            }
        }
        return -1L;
    }
}
