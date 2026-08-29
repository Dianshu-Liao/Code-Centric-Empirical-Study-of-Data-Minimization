package com.example.documentpicker;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DocumentRepository {

    private static final int MAX_RESULTS = 100;

    private final Context context;

    public DocumentRepository(Context context) {
        this.context = context.getApplicationContext();
    }

    public List<DocumentItem> loadSelectedDocuments(List<Uri> uris) {
        if (uris == null || uris.isEmpty()) {
            return Collections.emptyList();
        }

        ContentResolver resolver = context.getContentResolver();
        List<DocumentItem> items = new ArrayList<>();
        int count = Math.min(uris.size(), MAX_RESULTS);

        for (int i = 0; i < count; i++) {
            Uri uri = uris.get(i);
            DocumentItem item = queryMetadata(resolver, uri);
            if (item != null) {
                items.add(item);
            }
        }
        return items;
    }

    private DocumentItem queryMetadata(ContentResolver resolver, Uri uri) {
        String[] projection = new String[] {
                OpenableColumns.DISPLAY_NAME,
                OpenableColumns.SIZE,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED
        };

        try (Cursor cursor = resolver.query(uri, projection, null, null, null)) {
            if (cursor == null || !cursor.moveToFirst()) {
                return null;
            }

            int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
            int sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE);
            int mimeIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE);
            int modifiedIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED);

            String name = getStringSafely(cursor, nameIndex);
            long size = getLongSafely(cursor, sizeIndex);
            String mimeType = getStringSafely(cursor, mimeIndex);
            long lastModified = getLongSafely(cursor, modifiedIndex);

            return new DocumentItem(uri, name, mimeType, size, lastModified);
        }
    }

    private String getStringSafely(Cursor cursor, int index) {
        if (index < 0 || cursor.isNull(index)) {
            return null;
        }
        return cursor.getString(index);
    }

    private long getLongSafely(Cursor cursor, int index) {
        if (index < 0 || cursor.isNull(index)) {
            return -1L;
        }
        return cursor.getLong(index);
    }
}
