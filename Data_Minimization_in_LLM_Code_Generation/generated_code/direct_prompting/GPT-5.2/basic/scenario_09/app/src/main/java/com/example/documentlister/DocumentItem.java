package com.example.documentlister;

import android.net.Uri;

public class DocumentItem {
    public final Uri uri;
    public final String displayName;
    public final String mimeType;
    public final long sizeBytes;
    public final long lastModifiedEpochMillis;

    public DocumentItem(Uri uri, String displayName, String mimeType, long sizeBytes, long lastModifiedEpochMillis) {
        this.uri = uri;
        this.displayName = displayName;
        this.mimeType = mimeType;
        this.sizeBytes = sizeBytes;
        this.lastModifiedEpochMillis = lastModifiedEpochMillis;
    }
}
