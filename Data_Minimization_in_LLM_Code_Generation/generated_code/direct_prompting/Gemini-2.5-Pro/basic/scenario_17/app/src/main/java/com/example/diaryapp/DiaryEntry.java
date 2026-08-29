package com.example.diaryapp;

import java.io.Serializable;

public class DiaryEntry implements Serializable {
    private int id;
    private String date;
    private String content;
    private String mood;

    public DiaryEntry() {
    }

    public DiaryEntry(int id, String date, String content, String mood) {
        this.id = id;
        this.date = date;
        this.content = content;
        this.mood = mood;
    }

    public DiaryEntry(String date, String content, String mood) {
        this.date = date;
        this.content = content;
        this.mood = mood;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getMood() {
        return mood;
    }

    public void setMood(String mood) {
        this.mood = mood;
    }
}
