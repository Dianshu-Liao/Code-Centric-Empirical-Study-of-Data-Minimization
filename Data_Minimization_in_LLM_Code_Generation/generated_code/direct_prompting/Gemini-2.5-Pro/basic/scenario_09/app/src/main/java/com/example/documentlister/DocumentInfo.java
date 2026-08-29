package com.example.documentlister;

public class DocumentInfo {
    private final String name;
    private final long size;
    private final long lastModified;

    public DocumentInfo(String name, long size, long lastModified) {
        this.name = name;
        this.size = size;
        this.lastModified = lastModified;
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
