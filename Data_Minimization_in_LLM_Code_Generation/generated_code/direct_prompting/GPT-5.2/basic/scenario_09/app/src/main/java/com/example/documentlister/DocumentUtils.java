package com.example.documentlister;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import androidx.annotation.Nullable;

public class DocumentUtils {

    @Nullable
    public static DocumentItem readMetadata(ContentResolver resolver, Uri uri) {
        String name = null;
        String mime = null;
        long size = -1L;
        long lastModified = -1L;

        try {
            mime = resolver.getType(uri);

            String[] projection = new String[]{
                    OpenableColumns.DISPLAY_NAME,
                    OpenableColumns.SIZE,
                    "last_modified"
            };

            try (Cursor c = resolver.query(uri, projection, null, null, null)) {
                if (c != null && c.moveToFirst()) {
                    int nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (nameIdx >= 0) name = c.getString(nameIdx);

                    int sizeIdx = c.getColumnIndex(OpenableColumns.SIZE);
                    if (sizeIdx >= 0 && !c.isNull(sizeIdx)) size = c.getLong(sizeIdx);

                    int lmIdx = c.getColumnIndex("last_modified");
                    if (lmIdx >= 0 && !c.isNull(lmIdx)) lastModified = c.getLong(lmIdx);
                }
            }
        } catch (Exception e) {
            return null;
        }

        if (name == null) name = uri.getLastPathSegment();
        if (mime == null) mime = "application/octet-stream";

        return new DocumentItem(uri, name, mime, size, lastModified);
    }
}
