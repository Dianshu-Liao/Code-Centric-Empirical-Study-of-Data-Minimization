package com.example;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/**
 * Manages secure local storage for profile avatar images adhering to
 * Data Minimization Compliance Guidelines:
 * - App-private cache directory only (isolated from shared storage)
 * - Excluded from automatic cloud backups via backup_rules.xml
 * - Guarded logging with BuildConfig.DEBUG without sensitive user data
 * - Strict cleanup mechanisms upon deletion or lifecycle events
 */
public class AvatarStorageManager {

    private static final String TAG = "AvatarStorageManager";
    private static final String AVATAR_DIR = "avatars";
    private static final String AVATAR_FILE_NAME = "current_avatar.jpg";
    private static final String TEMP_PHOTO_FILE_NAME = "temp_camera_photo.jpg";

    private final Context context;

    public AvatarStorageManager(@NonNull Context context) {
        this.context = context.getApplicationContext();
    }

    /**
     * Gets or creates the app-private directory for avatar storage.
     */
    @NonNull
    private File getAvatarDirectory() {
        File dir = new File(context.getCacheDir(), AVATAR_DIR);
        if (!dir.exists()) {
            boolean created = dir.mkdirs();
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Avatar directory created: " + created);
            }
        }
        return dir;
    }

    /**
     * Creates a temporary FileProvider URI for taking a camera photo.
     */
    @Nullable
    public Uri createTempPhotoUri() {
        try {
            File avatarDir = getAvatarDirectory();
            File tempFile = new File(avatarDir, TEMP_PHOTO_FILE_NAME);
            if (tempFile.exists()) {
                boolean deleted = tempFile.delete();
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Previous temp file deleted: " + deleted);
                }
            }
            boolean newFileCreated = tempFile.createNewFile();
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Temp photo file created: " + newFileCreated);
            }

            String authority = context.getPackageName() + ".fileprovider";
            return FileProvider.getUriForFile(context, authority, tempFile);
        } catch (IOException e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error creating temp photo URI", e);
            }
            return null;
        }
    }

    /**
     * Processes the temporary camera photo, compresses it, and saves it as the active avatar.
     */
    public boolean saveAvatarFromTemp() {
        File avatarDir = getAvatarDirectory();
        File tempFile = new File(avatarDir, TEMP_PHOTO_FILE_NAME);
        File activeFile = new File(avatarDir, AVATAR_FILE_NAME);

        if (!tempFile.exists()) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Temp file does not exist to save as avatar");
            }
            return false;
        }

        try {
            // Downsample bitmap to minimize memory usage and data footprint
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = 2; // Reduce resolution appropriately for profile avatar
            Bitmap bitmap = BitmapFactory.decodeFile(tempFile.getAbsolutePath(), options);

            if (bitmap == null) {
                return false;
            }

            try (FileOutputStream out = new FileOutputStream(activeFile)) {
                // Compress JPEG to 85% quality for data minimization
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out);
                out.flush();
            } finally {
                bitmap.recycle();
            }

            // Immediately clear the temp photo file
            if (tempFile.exists()) {
                tempFile.delete();
            }

            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Avatar saved successfully");
            }
            return true;

        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error saving avatar", e);
            }
            return false;
        }
    }

    /**
     * Loads current active avatar bitmap if it exists.
     */
    @Nullable
    public Bitmap loadActiveAvatar() {
        File activeFile = new File(getAvatarDirectory(), AVATAR_FILE_NAME);
        if (!activeFile.exists()) {
            return null;
        }
        try {
            return BitmapFactory.decodeFile(activeFile.getAbsolutePath());
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error loading active avatar", e);
            }
            return null;
        }
    }

    /**
     * Securely deletes stored avatar files from disk.
     */
    public void clearAvatarData() {
        File avatarDir = getAvatarDirectory();
        File[] files = avatarDir.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.exists()) {
                    boolean deleted = file.delete();
                    if (BuildConfig.DEBUG) {
                        Log.d(TAG, "Deleted file: " + file.getName() + " status: " + deleted);
                    }
                }
            }
        }
    }
}
