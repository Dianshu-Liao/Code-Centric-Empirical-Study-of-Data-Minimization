package com.example.documentlister;

import android.net.Uri;

public class Document {
    private final Uri uri;
    private final String name;
    private final long size;
    private final long lastModified;

    public Document(Uri uri, String name, long size, long lastModified) {
        this.uri = uri;
        this.name = name;
        this.size = size;
        this.lastModified = lastModified;
    }

    public Uri getUri() {
        return uri;
    }

    public String getName() {
        return name;
    }

    public long getSize() {
        return size;
    }

    public long getLastModified() {
        return lastModified;
    }
}
