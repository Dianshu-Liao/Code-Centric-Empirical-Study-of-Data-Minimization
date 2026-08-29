package com.example.documentlister;

/**
 * Immutable value object holding the minimal set of metadata fields displayed
 * for a single user-selected document.
 *
 * Data-minimization: only the four fields strictly required to render the list
 * row are retained. The file content is never read or copied; only metadata
 * exposed by the provider is held, and only for the lifetime of the screen.
 */
final class DocumentItem {

    private final String displayName;
    private final long sizeBytes;      // -1 when unknown / not provided
    private final long lastModified;   // epoch millis, -1 when unknown
    private final String mimeType;     // null when unknown

    DocumentItem(String displayName, long sizeBytes, long lastModified, String mimeType) {
        this.displayName = displayName;
        this.sizeBytes = sizeBytes;
        this.lastModified = lastModified;
        this.mimeType = mimeType;
    }

    String getDisplayName() {
        return displayName;
    }

    long getSizeBytes() {
        return sizeBytes;
    }

    long getLastModified() {
        return lastModified;
    }

    String getMimeType() {
        return mimeType;
    }
}
