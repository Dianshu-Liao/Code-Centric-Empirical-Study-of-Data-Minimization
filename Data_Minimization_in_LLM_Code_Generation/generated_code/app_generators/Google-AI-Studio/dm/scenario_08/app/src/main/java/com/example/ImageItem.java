package com.example;

import android.net.Uri;

/**
 * Model representing a gallery image.
 * DATA MINIMIZATION: Retains only minimal essential metadata (id, uri, display name)
 * required to display image thumbnails in the UI. Excludes location, camera model,
 * and EXIF metadata.
 */
public class ImageItem {
    private final long id;
    private final Uri uri;
    private final String displayName;

    public ImageItem(long id, Uri uri, String displayName) {
        this.id = id;
        this.uri = uri;
        this.displayName = displayName != null ? displayName : "";
    }

    public long getId() {
        return id;
    }

    public Uri getUri() {
        return uri;
    }

    public String getDisplayName() {
        return displayName;
    }
}
