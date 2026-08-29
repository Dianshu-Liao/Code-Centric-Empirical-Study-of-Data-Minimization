package com.notes.app.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface NoteDao {

    @Query("SELECT * FROM notes ORDER BY pinned DESC, updated_at DESC")
    LiveData<List<Note>> getAllNotes();

    @Query("SELECT * FROM notes ORDER BY pinned DESC, updated_at DESC")
    List<Note> getAllNotesSync();

    @Query("SELECT * FROM notes ORDER BY pinned DESC, created_at DESC")
    LiveData<List<Note>> getAllNotesByCreatedAt();

    @Query("SELECT * FROM notes ORDER BY pinned DESC, title ASC")
    LiveData<List<Note>> getAllNotesByTitle();

    @Query("SELECT * FROM notes WHERE title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%' ORDER BY pinned DESC, updated_at DESC")
    LiveData<List<Note>> searchNotes(String query);

    @Query("SELECT * FROM notes WHERE id = :id")
    Note getNoteById(long id);

    @Query("SELECT * FROM notes WHERE id = :id")
    LiveData<Note> getNoteByIdLive(long id);

    @Insert
    long insert(Note note);

    @Update
    void update(Note note);

    @Delete
    void delete(Note note);

    @Query("DELETE FROM notes")
    void deleteAll();

    @Query("UPDATE notes SET pinned = :pinned WHERE id = :id")
    void setPinned(long id, boolean pinned);

    @Query("SELECT COUNT(*) FROM notes")
    int getCount();
}
