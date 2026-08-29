package com.example;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface NoteDao {
    @Insert
    long insert(Note note);

    @Update
    void update(Note note);

    @Delete
    void delete(Note note);

    @Query("DELETE FROM notes")
    void deleteAllNotes();

    @Query("SELECT * FROM notes ORDER BY isPinned DESC, timestamp DESC")
    LiveData<List<Note>> getAllNotesSortedDateDesc();

    @Query("SELECT * FROM notes ORDER BY isPinned DESC, timestamp ASC")
    LiveData<List<Note>> getAllNotesSortedDateAsc();

    @Query("SELECT * FROM notes ORDER BY isPinned DESC, title ASC")
    LiveData<List<Note>> getAllNotesSortedTitleAsc();

    @Query("SELECT * FROM notes WHERE title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%' ORDER BY isPinned DESC, timestamp DESC")
    LiveData<List<Note>> searchNotes(String query);

    @Query("SELECT * FROM notes WHERE id = :noteId LIMIT 1")
    Note getNoteByIdSync(int noteId);
}
