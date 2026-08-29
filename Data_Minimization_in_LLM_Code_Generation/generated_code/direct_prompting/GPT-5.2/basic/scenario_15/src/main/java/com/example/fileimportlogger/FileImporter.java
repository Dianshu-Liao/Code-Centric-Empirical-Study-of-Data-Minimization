package com.example.fileimportlogger;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FileImporter {

    public interface Listener {
        void onProgress(String message);
        void onError(String message, Throwable t);
        void onCompleted(int successCount, int failCount);
    }

    private final Context appContext;
    private final Listener listener;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public FileImporter(Context context, Listener listener) {
        this.appContext = context.getApplicationContext();
        this.listener = listener;
    }

    public void importFilesAsync(List<Uri> uris) {
        executor.execute(() -> importFiles(uris));
    }

    private void importFiles(List<Uri> uris) {
        int ok = 0;
        int fail = 0;

        ContentResolver cr = appContext.getContentResolver();

        for (int i = 0; i < uris.size(); i++) {
            Uri uri = uris.get(i);
            String name = safeDisplayName(cr, uri);
            listener.onProgress("[" + (i + 1) + "/" + uris.size() + "] Processing: " + name);

            try {
                long total = safeSize(cr, uri);
                processStream(cr, uri, total, name);
                ok++;
                listener.onProgress("Finished: " + name);
            } catch (Exception e) {
                fail++;
                listener.onError("Error processing: " + name, e);
            }
        }

        listener.onCompleted(ok, fail);
        executor.shutdown();
    }

    private void processStream(ContentResolver cr, Uri uri, long totalBytes, String name) throws IOException {
        byte[] buf = new byte[64 * 1024];
        long readTotal = 0;
        long lastReportAt = 0;

        try (InputStream in = new BufferedInputStream(cr.openInputStream(uri))) {
            if (in == null) throw new IOException("Unable to open input stream for uri: " + uri);

            int n;
            while ((n = in.read(buf)) != -1) {
                readTotal += n;

                // Simulate "import" work: we just read the file.
                // Report progress roughly every 256KB or on completion.
                if (readTotal - lastReportAt >= 256 * 1024) {
                    lastReportAt = readTotal;
                    listener.onProgress(progressLine(name, readTotal, totalBytes));
                }
            }
        }

        listener.onProgress(progressLine(name, readTotal, totalBytes));
    }

    private String progressLine(String name, long read, long total) {
        if (total > 0) {
            int pct = (int) Math.min(100, (read * 100) / total);
            return "Progress: " + name + " - " + pct + "% (" + read + "/" + total + " bytes)";
        } else {
            return "Progress: " + name + " - " + read + " bytes read";
        }
    }

    private String safeDisplayName(ContentResolver cr, Uri uri) {
        Cursor c = null;
        try {
            c = cr.query(uri, null, null, null, null);
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) {
                    String v = c.getString(idx);
                    if (v != null && !v.trim().isEmpty()) return v;
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        return uri.getLastPathSegment() != null ? uri.getLastPathSegment() : uri.toString();
    }

    private long safeSize(ContentResolver cr, Uri uri) {
        Cursor c = null;
        try {
            c = cr.query(uri, null, null, null, null);
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.SIZE);
                if (idx >= 0 && !c.isNull(idx)) {
                    return c.getLong(idx);
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        return -1;
    }
}
