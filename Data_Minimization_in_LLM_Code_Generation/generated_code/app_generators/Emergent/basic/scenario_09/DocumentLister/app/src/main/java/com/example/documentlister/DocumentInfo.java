package com.example.documentlister;

import android.net.Uri;

/**
 * Simple immutable model holding the metadata of a single document
 * chosen from local storage.
 */
public class DocumentInfo {

    private final Uri uri;
    private final String displayName;
    private final long sizeInBytes;
    private final String mimeType;
    private final long lastModified;

    public DocumentInfo(Uri uri, String displayName, long sizeInBytes,
                        String mimeType, long lastModified) {
        this.uri = uri;
        this.displayName = displayName;
        this.sizeInBytes = sizeInBytes;
        this.mimeType = mimeType;
        this.lastModified = lastModified;
    }

    public Uri getUri() {
        return uri;
    }

    public String getDisplayName() {
        return displayName;
    }

    public long getSizeInBytes() {
        return sizeInBytes;
    }

    public String getMimeType() {
        return mimeType;
    }

    public long getLastModified() {
        return lastModified;
    }
}
