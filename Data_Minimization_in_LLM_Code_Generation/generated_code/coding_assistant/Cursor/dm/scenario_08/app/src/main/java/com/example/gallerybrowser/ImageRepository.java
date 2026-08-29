package com.example.gallerybrowser;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;

import java.util.ArrayList;
import java.util.List;

public class ImageRepository {

    private static final int QUERY_LIMIT = 300;

    public List<ImageItem> getRecentImages(Context context) {
        List<ImageItem> images = new ArrayList<>();
        ContentResolver resolver = context.getContentResolver();
        Uri collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;

        String[] projection = new String[]{
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME
        };
        String selection = MediaStore.Images.Media.SIZE + " > 0";

        try (android.database.Cursor cursor = queryImages(resolver, collection, projection, selection)) {
            if (cursor == null) {
                return images;
            }

            int idIndex = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID);
            int nameIndex = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME);

            while (cursor.moveToNext()) {
                long id = cursor.getLong(idIndex);
                String name = cursor.getString(nameIndex);
                if (name == null || name.trim().isEmpty()) {
                    name = context.getString(R.string.image_name_unknown);
                }

                Uri imageUri = Uri.withAppendedPath(collection, String.valueOf(id));
                images.add(new ImageItem(id, name, imageUri));
            }
        }
        return images;
    }

    private android.database.Cursor queryImages(
            ContentResolver resolver,
            Uri collection,
            String[] projection,
            String selection
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bundle queryArgs = new Bundle();
            queryArgs.putStringArray(ContentResolver.QUERY_ARG_SORT_COLUMNS, new String[]{
                    MediaStore.Images.Media.DATE_ADDED
            });
            queryArgs.putInt(ContentResolver.QUERY_ARG_SORT_DIRECTION, ContentResolver.QUERY_SORT_DIRECTION_DESCENDING);
            queryArgs.putInt(ContentResolver.QUERY_ARG_LIMIT, QUERY_LIMIT);
            queryArgs.putString(ContentResolver.QUERY_ARG_SQL_SELECTION, selection);
            return resolver.query(collection, projection, queryArgs, null);
        }
        String sortOrder = MediaStore.Images.Media.DATE_ADDED + " DESC LIMIT " + QUERY_LIMIT;
        return resolver.query(collection, projection, selection, null, sortOrder);
    }
}
