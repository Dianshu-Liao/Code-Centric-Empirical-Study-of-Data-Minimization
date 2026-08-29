package com.example.draftsaver;

public class DraftMessage {

    private long id;
    private String content;
    private long timestamp;

    public DraftMessage(long id, String content, long timestamp) {
        this.id = id;
        this.content = content;
        this.timestamp = timestamp;
    }

    public DraftMessage(String content, long timestamp) {
        this(-1, content, timestamp);
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public String getPreview() {
        if (content == null) return "";
        return content.length() > 80 ? content.substring(0, 80) + "…" : content;
    }
}
