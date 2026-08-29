package com.example;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * Repository responsible for querying local MediaStore gallery images.
 * DATA MINIMIZATION COMPLIANCE:
 * 1. Explicit Projection Whitelisting: Only requests _ID, DISPLAY_NAME, DATE_ADDED, and SIZE.
 * 2. Strict Row Selection: Filters out corrupt or 0-byte images.
 * 3. Bounded Result Size: Enforces pagination / LIMIT (50 images max).
 * 4. Guarded Log Statements: Logs suppressed in release builds using BuildConfig.DEBUG.
 */
public class GalleryRepository {
    private static final String TAG = "GalleryRepository";
    private static final int RESULT_LIMIT = 50;

    public List<ImageItem> fetchGalleryImages(Context context) {
        List<ImageItem> images = new ArrayList<>();
        ContentResolver contentResolver = context.getContentResolver();

        // 1. Explicit projection whitelisting: retrieve ONLY essential columns
        String[] projection = new String[] {
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.SIZE
        };

        // 2. Strict row-level predicate selection
        String selection = MediaStore.Images.Media.SIZE + " > ?";
        String[] selectionArgs = new String[] { "0" };

        Uri collection = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                ? MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
                : MediaStore.Images.Media.EXTERNAL_CONTENT_URI;

        Cursor cursor = null;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                // 3. Bounded result size using Bundle query arguments for Android 8.0+
                Bundle queryArgs = new Bundle();
                queryArgs.putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION, projection != null ? selection : null);
                queryArgs.putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, selectionArgs);
                queryArgs.putStringArray(ContentResolver.QUERY_ARG_SORT_COLUMNS, new String[] { MediaStore.Images.Media.DATE_ADDED });
                queryArgs.putInt(ContentResolver.QUERY_ARG_SORT_DIRECTION, ContentResolver.QUERY_SORT_DIRECTION_DESCENDING);
                queryArgs.putInt(ContentResolver.QUERY_ARG_LIMIT, RESULT_LIMIT);

                cursor = contentResolver.query(collection, projection, queryArgs, null);
            } else {
                String sortOrder = MediaStore.Images.Media.DATE_ADDED + " DESC LIMIT " + RESULT_LIMIT;
                cursor = contentResolver.query(collection, projection, selection, selectionArgs, sortOrder);
            }

            if (cursor != null) {
                int idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID);
                int nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME);

                while (cursor.moveToNext()) {
                    long id = cursor.getLong(idColumn);
                    String name = cursor.getString(nameColumn);
                    Uri contentUri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id);

                    images.add(new ImageItem(id, contentUri, name));
                }
            }
        } catch (Exception e) {
            // Guarded log statement to prevent leaking sensitive information in production
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error querying MediaStore", e);
            }
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Fetched " + images.size() + " image items from MediaStore");
        }

        return images;
    }
}
