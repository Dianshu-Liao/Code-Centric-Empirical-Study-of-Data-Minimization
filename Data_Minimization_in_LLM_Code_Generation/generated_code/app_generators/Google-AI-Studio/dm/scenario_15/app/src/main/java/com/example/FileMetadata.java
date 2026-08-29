package com.example;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

/**
 * Encapsulates safe file metadata extracted using explicit projection maps
 * in accordance with ContentProvider Data Minimization Compliance Rules.
 */
public class FileMetadata {
    private final String displayName;
    private final long sizeBytes;
    private final String mimeType;
    private final Uri uri;

    // Explicit projection array whitelisting only necessary metadata columns
    public static final String[] PROJECTION_WHITELIST = new String[] {
            OpenableColumns.DISPLAY_NAME,
            OpenableColumns.SIZE
    };

    public FileMetadata(Uri uri, String displayName, long sizeBytes, String mimeType) {
        this.uri = uri;
        this.displayName = displayName != null ? displayName : "unknown_file";
        this.sizeBytes = Math.max(0, sizeBytes);
        this.mimeType = mimeType != null ? mimeType : "application/octet-stream";
    }

    public Uri getUri() {
        return uri;
    }

    public String getDisplayName() {
        return displayName;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public String getFormattedSize() {
        if (sizeBytes < 1024) {
            return sizeBytes + " B";
        } else if (sizeBytes < 1024 * 1024) {
            return String.format(java.util.Locale.US, "%.1f KB", sizeBytes / 1024.0);
        } else {
            return String.format(java.util.Locale.US, "%.2f MB", sizeBytes / (1024.0 * 1024.0));
        }
    }

    public String getMimeType() {
        return mimeType;
    }

    /**
     * Queries ContentResolver for file metadata using strict explicit projections.
     * Prevents over-fetching table columns or retrieving unneeded attributes.
     */
    public static FileMetadata fromUri(ContentResolver resolver, Uri uri) {
        if (resolver == null || uri == null) {
            return new FileMetadata(uri, "unknown", 0, "unknown");
        }

        String displayName = "Selected File";
        long size = 0;
        String mimeType = resolver.getType(uri);

        // Explicitly pass PROJECTION_WHITELIST instead of null projection
        try (Cursor cursor = resolver.query(uri, PROJECTION_WHITELIST, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                int sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE);

                if (nameIndex != -1 && !cursor.isNull(nameIndex)) {
                    displayName = cursor.getString(nameIndex);
                }
                if (sizeIndex != -1 && !cursor.isNull(sizeIndex)) {
                    size = cursor.getLong(sizeIndex);
                }
            }
        } catch (Exception e) {
            LogManager.getInstance().warning("Metadata query warning: " + e.getMessage());
        }

        return new FileMetadata(uri, displayName, size, mimeType);
    }
}
