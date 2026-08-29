package com.example.gallerybrowser;

import android.net.Uri;

/**
 * Immutable model for a single gallery image.
 *
 * Only the fields required to render a browsing thumbnail are retained
 * (content Uri + display name). No EXIF, location, path, size, owner, or other
 * metadata is stored, in line with data-minimization guidelines.
 */
public final class GalleryImage {

    private final Uri contentUri;
    private final String displayName;

    public GalleryImage(Uri contentUri, String displayName) {
        this.contentUri = contentUri;
        this.displayName = displayName;
    }

    public Uri getContentUri() {
        return contentUri;
    }

    public String getDisplayName() {
        return displayName;
    }
}
