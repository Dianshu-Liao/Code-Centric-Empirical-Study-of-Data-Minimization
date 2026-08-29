package com.example.documentbrowser;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import androidx.documentfile.provider.DocumentFile;

public final class DocumentMetadataResolver {

    private DocumentMetadataResolver() {
    }

    public static DocumentItem fromUri(Context context, Uri uri) {
        ContentResolver resolver = context.getContentResolver();

        String displayName = "Unknown";
        long sizeBytes = -1L;
        String mimeType = resolver.getType(uri);
        long lastModifiedMillis = -1L;

        try (Cursor cursor = resolver.query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (nameIndex >= 0) {
                    String name = cursor.getString(nameIndex);
                    if (name != null && !name.trim().isEmpty()) {
                        displayName = name;
                    }
                }

                int sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE);
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                    sizeBytes = cursor.getLong(sizeIndex);
                }
            }
        }

        DocumentFile docFile = DocumentFile.fromSingleUri(context, uri);
        if (docFile != null) {
            if (mimeType == null) {
                mimeType = docFile.getType();
            }
            lastModifiedMillis = docFile.lastModified();
        }

        if (mimeType == null || mimeType.trim().isEmpty()) {
            mimeType = "Unknown";
        }

        return new DocumentItem(uri, displayName, mimeType, sizeBytes, lastModifiedMillis);
    }
}
