package com.syncprofile.app.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface ProfileDao {

    @Query("SELECT * FROM user_profile WHERE id = 'default' LIMIT 1")
    LiveData<UserProfile> getProfileLive();

    @Query("SELECT * FROM user_profile WHERE id = 'default' LIMIT 1")
    UserProfile getProfileSync();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsertProfile(UserProfile profile);

    @Query("SELECT * FROM user_profile WHERE is_synced = 0 ORDER BY updated_at DESC LIMIT 10")
    List<UserProfile> getUnsyncedProfiles();

    @Query("UPDATE user_profile SET is_synced = 1 WHERE id = :profileId")
    void markSynced(String profileId);

    @Query("DELETE FROM user_profile WHERE id != 'default'")
    void deleteAllExceptDefault();
}
