package com.example.documentlister;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DocumentItem {

    private final String name;
    private final String path;
    private final long sizeBytes;
    private final long lastModified;
    private final String mimeType;

    public DocumentItem(String name, String path, long sizeBytes, long lastModified, String mimeType) {
        this.name = name;
        this.path = path;
        this.sizeBytes = sizeBytes;
        this.lastModified = lastModified;
        this.mimeType = mimeType;
    }

    public String getName() {
        return name;
    }

    public String getPath() {
        return path;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public long getLastModified() {
        return lastModified;
    }

    public String getMimeType() {
        return mimeType;
    }

    public String getFormattedSize() {
        if (sizeBytes < 1024) {
            return sizeBytes + " B";
        } else if (sizeBytes < 1024 * 1024) {
            return String.format(Locale.getDefault(), "%.1f KB", sizeBytes / 1024.0);
        } else if (sizeBytes < 1024 * 1024 * 1024) {
            return String.format(Locale.getDefault(), "%.1f MB", sizeBytes / (1024.0 * 1024.0));
        } else {
            return String.format(Locale.getDefault(), "%.1f GB", sizeBytes / (1024.0 * 1024.0 * 1024.0));
        }
    }

    public String getFormattedDate() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
        return sdf.format(new Date(lastModified));
    }

    public String getExtension() {
        int dotIndex = name.lastIndexOf('.');
        if (dotIndex == -1) return "";
        return name.substring(dotIndex).toLowerCase();
    }

    public String getSimpleMimeLabel() {
        if (mimeType == null || mimeType.isEmpty()) return "Unknown";

        if (mimeType.equals("application/pdf")) return "PDF";
        if (mimeType.equals("application/msword")
                || mimeType.equals("application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
            return "DOC";
        if (mimeType.equals("application/vnd.ms-excel")
                || mimeType.equals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            return "XLS";
        if (mimeType.equals("application/vnd.ms-powerpoint")
                || mimeType.equals("application/vnd.openxmlformats-officedocument.presentationml.presentation"))
            return "PPT";
        if (mimeType.startsWith("text/")) return "TXT";
        if (mimeType.startsWith("image/")) return "IMG";
        if (mimeType.startsWith("video/")) return "VID";
        if (mimeType.startsWith("audio/")) return "AUD";
        if (mimeType.equals("application/zip")
                || mimeType.equals("application/x-rar-compressed")
                || mimeType.equals("application/gzip"))
            return "ARC";
        if (mimeType.equals("application/vnd.android.package-archive")) return "APK";

        return "FILE";
    }
}
