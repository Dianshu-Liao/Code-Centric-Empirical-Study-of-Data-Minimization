package com.example.diary;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * A single diary entry persisted on the device via Room.
 */
@Entity(tableName = "diary_entries")
public class DiaryEntry {

    @PrimaryKey(autoGenerate = true)
    private long id;

    /** The main body of text for the day. */
    @NonNull
    private String text;

    /** Optional mood tag stored as {@link Mood#name()}. Defaults to NONE. */
    @NonNull
    private String mood;

    /** Creation / last-updated time in epoch milliseconds. */
    private long timestamp;

    public DiaryEntry(@NonNull String text, @NonNull String mood, long timestamp) {
        this.text = text;
        this.mood = mood;
        this.timestamp = timestamp;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    @NonNull
    public String getText() {
        return text;
    }

    public void setText(@NonNull String text) {
        this.text = text;
    }

    @NonNull
    public String getMood() {
        return mood;
    }

    public void setMood(@NonNull String mood) {
        this.mood = mood;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    /** Convenience accessor returning the typed mood. */
    public Mood moodEnum() {
        return Mood.fromName(mood);
    }
}
