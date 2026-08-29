package com.example.diaryapp.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface DiaryDao {

    @Insert
    long insert(DiaryEntry entry);

    // Data minimization: explicit columns (no SELECT *) and bounded result size.
    @Query("SELECT id, body, mood, created_at_ms AS createdAtEpochMs FROM diary_entries ORDER BY created_at_ms DESC LIMIT :limit")
    List<DiaryEntry> listRecent(int limit);

    @Query("DELETE FROM diary_entries WHERE id = :id")
    int deleteById(long id);

    // Optional retention helper (not wired to UI): delete entries older than a cutoff.
    @Query("DELETE FROM diary_entries WHERE created_at_ms < :cutoffEpochMs")
    int deleteOlderThan(long cutoffEpochMs);
}
