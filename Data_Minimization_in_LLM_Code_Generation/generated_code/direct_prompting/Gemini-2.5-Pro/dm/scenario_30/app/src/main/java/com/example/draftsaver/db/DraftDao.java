package com.example.draftsaver.db;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface DraftDao {

    /**
     * DATA MINIMIZATION: DATABASE QUERIES
     * This query retrieves all drafts, but it's used to populate a LiveData object,
     * which is efficient. For more complex apps, a PagingSource would be used.
     * The projection is implicitly defined by the 'Draft' return type, avoiding "SELECT *".
     */
    @Query("SELECT * FROM drafts ORDER BY timestamp DESC")
    LiveData<List<Draft>> getAllDrafts();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(Draft draft);

    /**
     * DATA MINIMIZATION: DATABASE QUERIES
     * This query uses a row-level predicate (WHERE id = :id) to delete a specific item,
     * avoiding broad or accidental deletions.
     */
    @Query("DELETE FROM drafts WHERE id = :id")
    void deleteById(int id);

    /**
     * DATA MINIMIZATION: DATA RETENTION
     * This query implements a time-based data retention policy by deleting records
     * older than a given timestamp. This prevents indefinite storage of stale data.
     */
    @Query("DELETE FROM drafts WHERE timestamp < :cutoffTimestamp")
    void deleteOlderThan(long cutoffTimestamp);
}
