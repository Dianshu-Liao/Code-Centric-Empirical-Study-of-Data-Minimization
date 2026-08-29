package com.example.diary;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

/**
 * Data access object for diary entries.
 */
@Dao
public interface DiaryDao {

    @Insert
    long insert(DiaryEntry entry);

    @Update
    void update(DiaryEntry entry);

    @Delete
    void delete(DiaryEntry entry);

    @Query("SELECT * FROM diary_entries ORDER BY timestamp DESC")
    LiveData<List<DiaryEntry>> getAllEntries();

    @Query("SELECT * FROM diary_entries WHERE id = :id LIMIT 1")
    DiaryEntry getById(long id);
}
