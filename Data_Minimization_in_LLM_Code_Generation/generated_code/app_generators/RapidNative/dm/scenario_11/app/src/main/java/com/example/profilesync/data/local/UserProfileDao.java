package com.example.profilesync.data.local;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.profilesync.data.model.UserProfile;

import java.util.List;

/**
 * Room DAO with explicit column whitelisting.
 * Every query lists only the columns strictly needed — never SELECT *.
 */
@Dao
public interface UserProfileDao {

    /**
     * Retrieve a single profile by id with only required columns.
     */
    @Query("SELECT id, display_name, email, bio, avatar_url, updated_at, sync_status "
            + "FROM user_profiles WHERE id = :profileId LIMIT 1")
    UserProfile getProfileById(String profileId);

    /**
     * Retrieve all profiles with minimal projection.
     * LIMIT bounds result size; pagination offset is caller-managed.
     */
    @Query("SELECT id, display_name, email, bio, avatar_url, updated_at, sync_status "
            + "FROM user_profiles ORDER BY updated_at DESC LIMIT :limit OFFSET :offset")
    List<UserProfile> getProfiles(int limit, int offset);

    /**
     * Fetch only profiles that are pending sync (status != 0).
     * Column-whitelisted to avoid pulling full rows unnecessarily.
     */
    @Query("SELECT id, display_name, email, bio, avatar_url, updated_at, sync_status "
            + "FROM user_profiles WHERE sync_status != 0 "
            + "ORDER BY updated_at ASC LIMIT 20")
    List<UserProfile> getPendingSyncProfiles();

    /**
     * Insert or replace a profile.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsertProfile(UserProfile profile);

    /**
     * Update only the sync_status column (minimizes writes).
     */
    @Query("UPDATE user_profiles SET sync_status = :status, updated_at = :updatedAt WHERE id = :profileId")
    void updateSyncStatus(String profileId, int status, long updatedAt);

    /**
     * Delete a profile by id — triggered on account deletion.
     */
    @Query("DELETE FROM user_profiles WHERE id = :profileId")
    void deleteProfile(String profileId);

    /**
     * Delete all profiles — used on credential reset / full logout cleanup.
     */
    @Query("DELETE FROM user_profiles")
    void deleteAllProfiles();
}
