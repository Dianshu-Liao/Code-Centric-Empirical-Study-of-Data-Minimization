package com.example.avatarapp;

import android.content.Context;

import androidx.annotation.NonNull;

import java.io.File;
import java.io.IOException;

public final class AvatarStorage {

    private static final String AVATAR_FILE_NAME = "avatar.jpg";
    private static final String TEMP_CAPTURE_FILE_NAME = "avatar_capture_tmp.jpg";

    private AvatarStorage() {}

    @NonNull
    public static File getAvatarFile(@NonNull Context context) {
        return new File(context.getFilesDir(), AVATAR_FILE_NAME);
    }

    @NonNull
    public static File getTempCaptureFile(@NonNull Context context) {
        return new File(context.getCacheDir(), TEMP_CAPTURE_FILE_NAME);
    }

    @NonNull
    public static File createTempCaptureFile(@NonNull Context context) throws IOException {
        File f = getTempCaptureFile(context);
        if (f.exists()) {
            //noinspection ResultOfMethodCallIgnored
            f.delete();
        }
        File parent = f.getParentFile();
        if (parent != null && !parent.exists()) {
            //noinspection ResultOfMethodCallIgnored
            parent.mkdirs();
        }
        if (!f.createNewFile()) {
            throw new IOException("Failed to create temp capture file");
        }
        return f;
    }
}
