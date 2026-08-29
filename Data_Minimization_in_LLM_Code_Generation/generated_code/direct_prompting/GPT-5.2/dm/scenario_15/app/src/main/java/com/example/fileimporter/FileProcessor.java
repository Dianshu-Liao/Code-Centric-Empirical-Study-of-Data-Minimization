package com.example.fileimporter;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;

import androidx.annotation.NonNull;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class FileProcessor {

    public interface Callback {
        void onProgress(@NonNull String message);
        void onError(@NonNull String message, @NonNull Throwable t);
        void onDone();
    }

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    private FileProcessor() {}

    public static void processAll(@NonNull final Context context,
                                  @NonNull final List<Uri> uris,
                                  @NonNull final Callback callback) {
        final Context appContext = context.getApplicationContext();
        final Handler main = new Handler(Looper.getMainLooper());

        EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                ContentResolver cr = appContext.getContentResolver();

                for (int i = 0; i < uris.size(); i++) {
                    final int index = i + 1;
                    final Uri uri = uris.get(i);

                    String displayName = safeGetDisplayName(cr, uri);
                    if (displayName == null) displayName = "(unknown)";

                    post(main, callback, "Processing " + index + "/" + uris.size() + ": " + displayName);

                    long totalBytes = 0L;
                    long checksum = 0L;

                    // Data minimization: read only what is needed for processing; do not persist file contents.
                    // Also avoid logging URIs or paths (can be sensitive).
                    try (InputStream in = cr.openInputStream(uri)) {
                        if (in == null) {
                            throw new IOException("ContentResolver returned null InputStream");
                        }
                        BufferedInputStream bin = new BufferedInputStream(in);
                        byte[] buf = new byte[8192];
                        int read;
                        while ((read = bin.read(buf)) != -1) {
                            totalBytes += read;
                            for (int j = 0; j < read; j++) {
                                checksum = (checksum + (buf[j] & 0xFF)) & 0xFFFFFFFFL;
                            }
                            if (totalBytes % (256 * 1024) < 8192) {
                                post(main, callback, "  ...read " + totalBytes + " bytes");
                            }
                        }
                    } catch (final Exception e) {
                        final String msg = "Failed processing " + displayName;
                        main.post(new Runnable() {
                            @Override
                            public void run() {
                                callback.onError(msg, e);
                            }
                        });
                        continue;
                    }

                    post(main, callback, "Finished " + displayName + " (" + totalBytes + " bytes, checksum=" + checksum + ")");
                }

                main.post(new Runnable() {
                    @Override
                    public void run() {
                        callback.onDone();
                    }
                });
            }
        });
    }

    private static void post(@NonNull Handler main, @NonNull final Callback callback, @NonNull final String msg) {
        main.post(new Runnable() {
            @Override
            public void run() {
                callback.onProgress(msg);
            }
        });
    }

    private static String safeGetDisplayName(@NonNull ContentResolver cr, @NonNull Uri uri) {
        // Data minimization: explicit projection; do not query unnecessary columns.
        final String[] projection = new String[]{OpenableColumns.DISPLAY_NAME};
        try (Cursor c = cr.query(uri, projection, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) return c.getString(idx);
            }
        } catch (Exception ignored) {
            // Avoid leaking details; caller will handle unknown name.
        }
        return null;
    }
}
