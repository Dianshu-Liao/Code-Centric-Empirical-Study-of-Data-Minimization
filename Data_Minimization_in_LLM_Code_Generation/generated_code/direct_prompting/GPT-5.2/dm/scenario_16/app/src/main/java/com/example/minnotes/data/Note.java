package com.example.minnotes.data;

public class Note {
    public long id;
    public String title;
    public String body;
    public long updatedAtMs;

    public Note(long id, String title, String body, long updatedAtMs) {
        this.id = id;
        this.title = title;
        this.body = body;
        this.updatedAtMs = updatedAtMs;
    }
}
