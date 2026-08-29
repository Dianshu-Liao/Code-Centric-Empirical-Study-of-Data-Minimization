package com.example.minimaldiary.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

/**
 * DATA MINIMIZATION: Database queries are specific. They use row-level predicates (e.g., WHERE id = :id)
 * and avoid retrieving entire tables when only a single row is needed. Projections are implicitly
 * handled by Room mapping to the DiaryEntry entity, ensuring only defined columns are retrieved.
 */
@Dao
public interface DiaryEntryDao {

    @Query("SELECT * FROM diary_entries ORDER BY entry_date DESC")
    LiveData<List<DiaryEntry>> getAllEntries();

    @Query("SELECT * FROM diary_entries WHERE id = :id")
    LiveData<DiaryEntry> getEntryById(int id);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(DiaryEntry entry);

    @Update
    void update(DiaryEntry entry);

    @Delete
    void delete(DiaryEntry entry);
}
