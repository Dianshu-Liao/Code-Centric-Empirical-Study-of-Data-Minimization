package com.example;

import java.io.Serializable;
import java.text.DateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Model representing metadata for a local document selected via Storage Access Framework.
 */
public class DocumentMetadata implements Serializable {
    private long id;
    private String uriString;
    private String displayName;
    private long sizeBytes;
    private String mimeType;
    private long lastModified;
    private int flags;

    public DocumentMetadata() {
    }

    public DocumentMetadata(String uriString, String displayName, long sizeBytes, String mimeType, long lastModified, int flags) {
        this.uriString = uriString;
        this.displayName = displayName;
        this.sizeBytes = sizeBytes;
        this.mimeType = mimeType;
        this.lastModified = lastModified;
        this.flags = flags;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getUriString() {
        return uriString;
    }

    public void setUriString(String uriString) {
        this.uriString = uriString;
    }

    public String getDisplayName() {
        return displayName != null && !displayName.isEmpty() ? displayName : "Unknown Document";
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public void setSizeBytes(long sizeBytes) {
        this.sizeBytes = sizeBytes;
    }

    public String getMimeType() {
        return mimeType != null && !mimeType.isEmpty() ? mimeType : "application/octet-stream";
    }

    public void setMimeType(String mimeType) {
        this.mimeType = mimeType;
    }

    public long getLastModified() {
        return lastModified;
    }

    public void setLastModified(long lastModified) {
        this.lastModified = lastModified;
    }

    public int getFlags() {
        return flags;
    }

    public void setFlags(int flags) {
        this.flags = flags;
    }

    public String getFormattedSize() {
        if (sizeBytes <= 0) {
            return "Size unknown";
        }
        if (sizeBytes < 1024) {
            return sizeBytes + " B";
        }
        int exp = (int) (Math.log(sizeBytes) / Math.log(1024));
        char pre = "KMGTPE".charAt(exp - 1);
        return String.format(Locale.getDefault(), "%.1f %cB", sizeBytes / Math.pow(1024, exp), pre);
    }

    public String getFormattedDate() {
        if (lastModified <= 0) {
            return "Unknown date";
        }
        return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault()).format(new Date(lastModified));
    }
}
