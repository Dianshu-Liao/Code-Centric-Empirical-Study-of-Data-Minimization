package com.example.scenario15;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public final class FileMetadataResolver {

    public static final class FileMetadata {
        private final String safeName;
        private final long sizeBytes;

        FileMetadata(String safeName, long sizeBytes) {
            this.safeName = safeName;
            this.sizeBytes = sizeBytes;
        }

        public String getSafeName() {
            return safeName;
        }

        public long getSizeBytes() {
            return sizeBytes;
        }
    }

    private FileMetadataResolver() {
    }

    @NonNull
    public static FileMetadata resolve(@NonNull ContentResolver resolver, @NonNull Uri uri) {
        String safeName = "imported_file";
        long sizeBytes = -1L;

        String[] projection = new String[]{
                OpenableColumns.DISPLAY_NAME,
                OpenableColumns.SIZE
        };

        Cursor cursor = null;
        try {
            cursor = resolver.query(uri, projection, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                int sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE);

                if (nameIdx >= 0) {
                    safeName = sanitizeName(cursor.getString(nameIdx));
                }
                if (sizeIdx >= 0) {
                    sizeBytes = cursor.getLong(sizeIdx);
                }
            }
        } catch (Exception e) {
            SafeLogger.error("Metadata resolution failed", e);
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }

        return new FileMetadata(safeName, sizeBytes);
    }

    @NonNull
    private static String sanitizeName(@Nullable String value) {
        if (value == null || value.trim().isEmpty()) {
            return "imported_file";
        }
        return value.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
