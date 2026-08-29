package com.example;

import android.net.Uri;
import java.text.DateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Model class representing a document file and its basic metadata.
 */
public class DocumentItem {
    private final Uri uri;
    private final String fileName;
    private final long fileSize;
    private final String mimeType;
    private final long lastModified;

    public DocumentItem(Uri uri, String fileName, long fileSize, String mimeType, long lastModified) {
        this.uri = uri;
        this.fileName = fileName != null ? fileName : "Unknown File";
        this.fileSize = fileSize;
        this.mimeType = mimeType != null ? mimeType : "unknown/mime";
        this.lastModified = lastModified;
    }

    public Uri getUri() {
        return uri;
    }

    public String getFileName() {
        return fileName;
    }

    public long getFileSize() {
        return fileSize;
    }

    public String getMimeType() {
        return mimeType;
    }

    public long getLastModified() {
        return lastModified;
    }

    public String getFormattedSize() {
        if (fileSize <= 0) {
            return "Unknown size";
        }
        if (fileSize < 1024) {
            return fileSize + " B";
        }
        int exp = (int) (Math.log(fileSize) / Math.log(1024));
        char pre = "KMGTPE".charAt(exp - 1);
        return String.format(Locale.US, "%.2f %cB", fileSize / Math.pow(1024, exp), pre);
    }

    public String getFormattedLastModified() {
        if (lastModified <= 0) {
            return "N/A";
        }
        Date date = new Date(lastModified);
        return DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, Locale.getDefault()).format(date);
    }
}
