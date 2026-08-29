package com.example.draftmessages.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

/**
 * Data access object for reading and writing drafts to the local database.
 */
@Dao
public interface DraftDao {

    @Query("SELECT * FROM drafts ORDER BY updatedAt DESC")
    LiveData<List<Draft>> getAllDrafts();

    @Query("SELECT * FROM drafts WHERE id = :id LIMIT 1")
    Draft getDraftById(long id);

    @Insert
    long insert(Draft draft);

    @Update
    void update(Draft draft);

    @Delete
    void delete(Draft draft);

    @Query("DELETE FROM drafts WHERE id = :id")
    void deleteById(long id);
}
