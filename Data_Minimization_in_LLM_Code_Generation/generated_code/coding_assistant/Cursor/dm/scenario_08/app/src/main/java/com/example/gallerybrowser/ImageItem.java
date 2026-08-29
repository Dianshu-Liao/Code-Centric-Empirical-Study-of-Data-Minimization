package com.example.gallerybrowser;

import android.net.Uri;

public class ImageItem {
    private final long id;
    private final String name;
    private final Uri contentUri;

    public ImageItem(long id, String name, Uri contentUri) {
        this.id = id;
        this.name = name;
        this.contentUri = contentUri;
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Uri getContentUri() {
        return contentUri;
    }
}
