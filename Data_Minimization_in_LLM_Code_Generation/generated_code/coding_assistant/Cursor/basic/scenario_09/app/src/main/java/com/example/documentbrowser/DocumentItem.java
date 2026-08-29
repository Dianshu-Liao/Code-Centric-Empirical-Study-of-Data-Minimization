package com.example.documentbrowser;

import android.net.Uri;

public class DocumentItem {
    private final Uri uri;
    private final String displayName;
    private final String mimeType;
    private final long sizeBytes;
    private final long lastModifiedMillis;

    public DocumentItem(Uri uri, String displayName, String mimeType, long sizeBytes, long lastModifiedMillis) {
        this.uri = uri;
        this.displayName = displayName;
        this.mimeType = mimeType;
        this.sizeBytes = sizeBytes;
        this.lastModifiedMillis = lastModifiedMillis;
    }

    public Uri getUri() {
        return uri;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getMimeType() {
        return mimeType;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public long getLastModifiedMillis() {
        return lastModifiedMillis;
    }
}
