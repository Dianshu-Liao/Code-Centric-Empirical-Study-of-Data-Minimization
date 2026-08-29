package com.example;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface SessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertSession(SessionData sessionData);

    @Update
    void updateSession(SessionData sessionData);

    @Query("SELECT * FROM session_data WHERE isActive = 1 ORDER BY loginTimestamp DESC LIMIT 1")
    LiveData<SessionData> getActiveSession();

    @Query("SELECT * FROM session_data ORDER BY loginTimestamp DESC")
    LiveData<List<SessionData>> getAllSessions();

    @Query("UPDATE session_data SET isActive = 0 WHERE isActive = 1")
    void invalidateAllSessions();

    @Query("DELETE FROM session_data")
    void deleteAllSessions();
}
