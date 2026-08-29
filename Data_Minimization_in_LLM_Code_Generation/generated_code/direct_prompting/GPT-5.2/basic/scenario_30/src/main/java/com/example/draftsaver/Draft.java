package com.example.draftsaver;

public class Draft {
    public final long id;
    public final String to;
    public final String message;
    public final long createdAt;

    public Draft(long id, String to, String message, long createdAt) {
        this.id = id;
        this.to = to;
        this.message = message;
        this.createdAt = createdAt;
    }
}
