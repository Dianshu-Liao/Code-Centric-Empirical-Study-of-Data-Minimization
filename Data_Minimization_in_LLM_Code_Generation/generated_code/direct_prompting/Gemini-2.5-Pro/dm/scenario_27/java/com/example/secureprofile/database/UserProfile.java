package com.example.secureprofile.database;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

// GUIDELINE: For app-local databases, explicitly specify required columns.
@Entity(tableName = "user_profile")
public class UserProfile {

    @PrimaryKey(autoGenerate = true)
    public int id;

    @ColumnInfo(name = "name")
    public String name;

    @ColumnInfo(name = "email")
    public String email;

    public UserProfile(String name, String email) {
        this.name = name;
        this.email = email;
    }
}
