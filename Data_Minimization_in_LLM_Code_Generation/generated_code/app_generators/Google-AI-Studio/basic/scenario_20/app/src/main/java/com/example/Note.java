package com.example;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class Note {
    private long id;
    private String title;
    private String encryptedContent;
    private String iv;
    private long timestamp;

    public Note() {
        this.timestamp = System.currentTimeMillis();
    }

    public Note(String title, String encryptedContent, String iv) {
        this.title = title;
        this.encryptedContent = encryptedContent;
        this.iv = iv;
        this.timestamp = System.currentTimeMillis();
    }

    public Note(long id, String title, String encryptedContent, String iv, long timestamp) {
        this.id = id;
        this.title = title;
        this.encryptedContent = encryptedContent;
        this.iv = iv;
        this.timestamp = timestamp;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getEncryptedContent() {
        return encryptedContent;
    }

    public void setEncryptedContent(String encryptedContent) {
        this.encryptedContent = encryptedContent;
    }

    public String getIv() {
        return iv;
    }

    public void setIv(String iv) {
        this.iv = iv;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public String getFormattedDate() {
        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }
}
