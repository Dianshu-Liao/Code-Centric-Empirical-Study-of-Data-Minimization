package com.example.scenario27.data;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

import com.example.scenario27.model.UserProfile;

public class UserProfileRepository {
    private static final String[] PROFILE_PROJECTION = new String[]{
            ProfileContract.ProfileEntry.COLUMN_USER_ID,
            ProfileContract.ProfileEntry.COLUMN_NAME,
            ProfileContract.ProfileEntry.COLUMN_EMAIL,
            ProfileContract.ProfileEntry.COLUMN_UPDATED_AT
    };

    private final ContentResolver contentResolver;

    public UserProfileRepository(Context context) {
        this.contentResolver = context.getContentResolver();
    }

    public void saveProfile(UserProfile profile) {
        ContentValues values = new ContentValues();
        values.put(ProfileContract.ProfileEntry.COLUMN_USER_ID, profile.getUserId());
        values.put(ProfileContract.ProfileEntry.COLUMN_NAME, profile.getDisplayName());
        values.put(ProfileContract.ProfileEntry.COLUMN_EMAIL, profile.getEmail());
        values.put(ProfileContract.ProfileEntry.COLUMN_UPDATED_AT, profile.getUpdatedAtEpochMillis());
        contentResolver.insert(ProfileContract.CONTENT_URI, values);
    }

    public UserProfile getProfileByUserId(String userId) {
        Uri itemUri = Uri.withAppendedPath(ProfileContract.CONTENT_URI, userId);
        String selection = ProfileContract.ProfileEntry.COLUMN_USER_ID + " = ?";
        String[] selectionArgs = new String[]{userId};
        try (Cursor cursor = contentResolver.query(itemUri, PROFILE_PROJECTION, selection, selectionArgs, null)) {
            if (cursor == null || !cursor.moveToFirst()) {
                return null;
            }
            String id = cursor.getString(cursor.getColumnIndexOrThrow(ProfileContract.ProfileEntry.COLUMN_USER_ID));
            String name = cursor.getString(cursor.getColumnIndexOrThrow(ProfileContract.ProfileEntry.COLUMN_NAME));
            String email = cursor.getString(cursor.getColumnIndexOrThrow(ProfileContract.ProfileEntry.COLUMN_EMAIL));
            long updatedAt = cursor.getLong(cursor.getColumnIndexOrThrow(ProfileContract.ProfileEntry.COLUMN_UPDATED_AT));
            return new UserProfile(id, name, email, updatedAt);
        }
    }

    public void deleteProfileByUserId(String userId) {
        Uri itemUri = Uri.withAppendedPath(ProfileContract.CONTENT_URI, userId);
        contentResolver.delete(itemUri, null, null);
    }
}
