package com.example.secureprofile.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

@Dao
public interface UserProfileDao {

    // GUIDELINE: Avoid retrieving entire tables unless strictly necessary.
    // This query retrieves only the single, most recent user profile.
    @Query("SELECT * FROM user_profile ORDER BY id DESC LIMIT 1")
    UserProfile getUserProfile();

    // GUIDELINE: Apply row-level predicates.
    // This query deletes a specific user, not all users.
    @Query("DELETE FROM user_profile WHERE id = :id")
    void deleteById(int id);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(UserProfile userProfile);

    @Query("DELETE FROM user_profile")
    void clear();
}
