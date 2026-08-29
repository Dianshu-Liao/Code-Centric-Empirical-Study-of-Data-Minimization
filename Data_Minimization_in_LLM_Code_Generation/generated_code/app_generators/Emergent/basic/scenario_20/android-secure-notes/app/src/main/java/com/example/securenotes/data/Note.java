package com.example.securenotes.data;

/**
 * In-memory representation of a note. The {@code content} field always holds
 * the decrypted plain text once loaded from the repository; it is never stored
 * on disk in this form.
 */
public final class Note {

    private long id;
    private String title;
    private String content;
    private long updatedAt;

    public Note(long id, String title, String content, long updatedAt) {
        this.id = id;
        this.title = title;
        this.content = content;
        this.updatedAt = updatedAt;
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

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }
}
