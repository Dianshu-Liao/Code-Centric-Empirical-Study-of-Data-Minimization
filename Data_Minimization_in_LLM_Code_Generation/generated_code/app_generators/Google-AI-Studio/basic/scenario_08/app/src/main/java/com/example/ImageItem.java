package com.example;

import android.net.Uri;

public class ImageItem {
    private final long id;
    private final Uri uri;
    private final String name;
    private final long size;
    private final long dateAdded;

    public ImageItem(long id, Uri uri, String name, long size, long dateAdded) {
        this.id = id;
        this.uri = uri;
        this.name = name;
        this.size = size;
        this.dateAdded = dateAdded;
    }

    public long getId() {
        return id;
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

    public long getDateAdded() {
        return dateAdded;
    }
}
