package com.example.otpcache.data;

public class CodeEntry {
    public final long id;
    public final String label;
    public final String code;
    public final long createdAtMillis;
    public final long expiresAtMillis;

    public CodeEntry(long id, String label, String code, long createdAtMillis, long expiresAtMillis) {
        this.id = id;
        this.label = label;
        this.code = code;
        this.createdAtMillis = createdAtMillis;
        this.expiresAtMillis = expiresAtMillis;
    }
}
