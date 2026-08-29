package com.example;

public class DraftMessage {
    private long id;
    private String recipient;
    private String subject;
    private String body;
    private long timestamp;
    private String category;

    public DraftMessage() {
        this.id = -1;
        this.recipient = "";
        this.subject = "";
        this.body = "";
        this.timestamp = System.currentTimeMillis();
        this.category = "General";
    }

    public DraftMessage(long id, String recipient, String subject, String body, long timestamp, String category) {
        this.id = id;
        this.recipient = recipient;
        this.subject = subject;
        this.body = body;
        this.timestamp = timestamp;
        this.category = category;
    }

    public DraftMessage(String recipient, String subject, String body, String category) {
        this.id = -1;
        this.recipient = recipient;
        this.subject = subject;
        this.body = body;
        this.timestamp = System.currentTimeMillis();
        this.category = category;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getRecipient() {
        return recipient;
    }

    public void setRecipient(String recipient) {
        this.recipient = recipient;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public boolean isEmpty() {
        return (recipient == null || recipient.trim().isEmpty()) &&
               (subject == null || subject.trim().isEmpty()) &&
               (body == null || body.trim().isEmpty());
    }
}
