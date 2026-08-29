package com.example.diaryapp.data;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "diary_entries",
        indices = {
                @Index(value = {"created_at_ms"})
        }
)
public class DiaryEntry {

    @PrimaryKey(autoGenerate = true)
    public long id;

    // Data minimization: store only the entry body and optional mood.
    @ColumnInfo(name = "body")
    public String body;

    @ColumnInfo(name = "mood")
    public String mood; // nullable

    @ColumnInfo(name = "created_at_ms")
    public long createdAtEpochMs;

    public static DiaryEntry create(String body, String moodNullable) {
        DiaryEntry e = new DiaryEntry();
        e.body = body;
        e.mood = moodNullable;
        e.createdAtEpochMs = System.currentTimeMillis();
        return e;
    }
}
