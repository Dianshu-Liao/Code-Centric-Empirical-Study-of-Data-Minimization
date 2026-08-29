package com.documentbrowser;

import android.net.Uri;

public class Document {
    private final String id;
    private final String displayName;
    private final String mimeType;
    private final long size;
    private final long lastModified;
    private final Uri uri;

    public Document(String id, String displayName, String mimeType, 
                    long size, long lastModified, Uri uri) {
        this.id = id;
        this.displayName = displayName;
        this.mimeType = mimeType;
        this.size = size;
        this.lastModified = lastModified;
        this.uri = uri;
    }

    public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    public String getMimeType() { return mimeType; }
    public long getSize() { return size; }
    public long getLastModified() { return lastModified; }
    public Uri getUri() { return uri; }
}