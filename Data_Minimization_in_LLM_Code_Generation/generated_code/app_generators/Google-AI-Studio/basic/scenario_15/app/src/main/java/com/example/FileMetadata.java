package com.example;

import android.net.Uri;

public class FileMetadata {
    private final String name;
    private final long size;
    private final Uri uri;
    private final String mimeType;

    public FileMetadata(String name, long size, Uri uri, String mimeType) {
        this.name = name;
        this.size = size;
        this.uri = uri;
        this.mimeType = mimeType;
    }

    public String getName() {
        return name;
    }

    public long getSize() {
        return size;
    }

    public Uri getUri() {
        return uri;
    }

    public String getMimeType() {
        return mimeType;
    }
}
