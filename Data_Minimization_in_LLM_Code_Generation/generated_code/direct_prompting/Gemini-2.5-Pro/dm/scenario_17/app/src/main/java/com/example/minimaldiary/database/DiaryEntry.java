package com.example.minimaldiary.database;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.TypeConverters;

import java.util.Date;

/**
 * DATA MINIMIZATION: The database schema is explicitly defined with only the necessary columns.
 * This avoids collecting or storing extraneous data.
 */
@Entity(tableName = "diary_entries")
@TypeConverters(DateConverter.class)
public class DiaryEntry {

    @PrimaryKey(autoGenerate = true)
    public int id;

    @ColumnInfo(name = "entry_date")
    public Date date;

    @ColumnInfo(name = "entry_content")
    public String content;

    @ColumnInfo(name = "entry_mood")
    public String mood; // e.g., "Happy", "Sad", etc. Can be null.

    public DiaryEntry(Date date, String content, String mood) {
        this.date = date;
        this.content = content;
        this.mood = mood;
    }
}
