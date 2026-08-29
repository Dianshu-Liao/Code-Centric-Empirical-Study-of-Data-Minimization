package com.example.draftsaver.db;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * DATA MINIMIZATION: DATABASE SCHEMA
 * This entity class defines the minimal data required for a draft.
 * It only includes an ID, the content, and a timestamp for retention policies.
 * No unnecessary or sensitive columns are included.
 */
@Entity(tableName = "drafts")
public class Draft {

    @PrimaryKey(autoGenerate = true)
    public int id;

    @ColumnInfo(name = "content")
    public String content;

    @ColumnInfo(name = "timestamp")
    public long timestamp;

    public Draft(String content, long timestamp) {
        this.content = content;
        this.timestamp = timestamp;
    }
}
