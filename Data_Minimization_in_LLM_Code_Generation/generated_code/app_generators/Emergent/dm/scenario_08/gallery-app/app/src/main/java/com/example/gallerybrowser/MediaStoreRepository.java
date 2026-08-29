package com.example.gallerybrowser;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * Reads image entries from the system MediaStore ContentProvider.
 *
 * Data-minimization measures applied here:
 *   - EXPLICIT projection: only _ID and DISPLAY_NAME are requested. The entire
 *     table (paths, size, EXIF, location, date, owner package, etc.) is never
 *     retrieved.
 *   - SELECTION clause restricts rows to standard image MIME types only.
 *   - LIMIT / OFFSET pagination bounds every result set so we never pull the
 *     whole gallery into memory at once.
 */
final class MediaStoreRepository {

    private static final String TAG = "MediaStoreRepo";

    /** Whitelisted columns only. */
    private static final String[] PROJECTION = new String[] {
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME
    };

    /** Row-level predicate: restrict to common image MIME types. */
    private static final String SELECTION =
            MediaStore.Images.Media.MIME_TYPE + " IN (?, ?, ?)";
    private static final String[] SELECTION_ARGS = new String[] {
            "image/jpeg", "image/png", "image/webp"
    };

    private static final String SORT_COLUMN = MediaStore.Images.Media.DATE_ADDED;

    private MediaStoreRepository() { }

    /**
     * Loads one bounded page of images.
     *
     * @param resolver the content resolver
     * @param offset   zero-based row offset
     * @param limit    maximum number of rows to return (bounded result size)
     * @return a bounded list of {@link GalleryImage}
     */
    static List<GalleryImage> queryImages(ContentResolver resolver, int offset, int limit) {
        List<GalleryImage> images = new ArrayList<>();
        Uri collection = imageCollectionUri();

        Cursor cursor;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // API 26+: express LIMIT/OFFSET/ORDER via a query Bundle (no SQL injection surface).
            Bundle args = new Bundle();
            args.putString(ContentResolver.QUERY_ARG_SQL_SELECTION, SELECTION);
            args.putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, SELECTION_ARGS);
            args.putStringArray(ContentResolver.QUERY_ARG_SORT_COLUMNS, new String[] { SORT_COLUMN });
            args.putInt(ContentResolver.QUERY_ARG_SORT_DIRECTION,
                    ContentResolver.QUERY_SORT_DIRECTION_DESCENDING);
            args.putInt(ContentResolver.QUERY_ARG_LIMIT, limit);
            args.putInt(ContentResolver.QUERY_ARG_OFFSET, offset);
            cursor = resolver.query(collection, PROJECTION, args, null);
        } else {
            // Legacy path: bound the result with a LIMIT clause appended to the sort order.
            String sortOrder = SORT_COLUMN + " DESC LIMIT " + limit + " OFFSET " + offset;
            cursor = resolver.query(collection, PROJECTION, SELECTION, SELECTION_ARGS, sortOrder);
        }

        if (cursor == null) {
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Query returned a null cursor.");
            }
            return images;
        }

        try {
            int idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID);
            int nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME);

            while (cursor.moveToNext()) {
                long id = cursor.getLong(idColumn);
                String name = cursor.getString(nameColumn);
                Uri contentUri = ContentUris.withAppendedId(collection, id);
                images.add(new GalleryImage(contentUri, name));
            }
        } finally {
            cursor.close();
        }

        if (BuildConfig.DEBUG) {
            // Log only a non-sensitive count, never the file names or URIs themselves.
            Log.d(TAG, "Loaded page: offset=" + offset + " count=" + images.size());
        }
        return images;
    }

    private static Uri imageCollectionUri() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL);
        }
        return MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
    }
}
