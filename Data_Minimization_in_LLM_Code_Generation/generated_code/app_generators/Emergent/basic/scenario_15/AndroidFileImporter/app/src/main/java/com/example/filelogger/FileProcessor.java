package com.example.filelogger;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import java.io.BufferedInputStream;
import java.io.InputStream;

/**
 * Reads a locally imported file (identified by its {@link Uri}) chunk by chunk on a
 * background thread, reporting progress and any errors through the shared {@link Logger}.
 */
public class FileProcessor {

    private static final int BUFFER_SIZE = 8 * 1024; // 8 KB chunks

    private final ContentResolver resolver;
    private final Logger logger;

    public FileProcessor(ContentResolver resolver, Logger logger) {
        this.resolver = resolver;
        this.logger = logger;
    }

    /**
     * Processes the file referenced by {@code uri}. This method is blocking and must be
     * invoked from a background thread.
     */
    public void process(Uri uri) {
        String name = queryDisplayName(uri);
        long size = querySize(uri);

        logger.info("Starting import of \"" + name + "\"");
        if (size >= 0) {
            logger.info("Reported file size: " + size + " bytes");
        } else {
            logger.info("File size unknown, will read until end of stream");
        }

        InputStream input = null;
        try {
            input = resolver.openInputStream(uri);
            if (input == null) {
                logger.error("Could not open an input stream for the selected file");
                return;
            }

            BufferedInputStream buffered = new BufferedInputStream(input);
            byte[] buffer = new byte[BUFFER_SIZE];

            long totalRead = 0;
            int chunkIndex = 0;
            int lastReportedPercent = -1;
            int bytesRead;

            while ((bytesRead = buffered.read(buffer)) != -1) {
                totalRead += bytesRead;
                chunkIndex++;

                // Simulated per-chunk work; a real app would parse or transform the bytes here.
                handleChunk(buffer, bytesRead, chunkIndex);

                if (size > 0) {
                    int percent = (int) ((totalRead * 100) / size);
                    if (percent != lastReportedPercent) {
                        lastReportedPercent = percent;
                        logger.progress("Progress: " + percent + "%  ("
                                + totalRead + "/" + size + " bytes)");
                    }
                } else {
                    logger.progress("Read chunk #" + chunkIndex + ", total "
                            + totalRead + " bytes");
                }
            }

            logger.success("Import complete: processed " + totalRead
                    + " bytes in " + chunkIndex + " chunks");

        } catch (SecurityException e) {
            logger.error("Permission denied while reading the file", e);
        } catch (Exception e) {
            logger.error("Failed while processing the file", e);
        } finally {
            closeQuietly(input);
        }
    }

    /**
     * Placeholder for actual processing of a single chunk. Throwing here would be caught
     * and logged as an error by {@link #process(Uri)}.
     */
    private void handleChunk(byte[] buffer, int length, int chunkIndex) {
        if (length <= 0) {
            throw new IllegalStateException("Empty chunk received at index " + chunkIndex);
        }
        // Intentionally left minimal: replace with real parsing / transformation.
    }

    private String queryDisplayName(Uri uri) {
        String name = "unknown";
        Cursor cursor = null;
        try {
            cursor = resolver.query(uri, null, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) {
                    name = cursor.getString(index);
                }
            }
        } catch (Exception e) {
            logger.error("Could not read the file name", e);
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return name;
    }

    private long querySize(Uri uri) {
        long size = -1;
        Cursor cursor = null;
        try {
            cursor = resolver.query(uri, null, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.SIZE);
                if (index >= 0 && !cursor.isNull(index)) {
                    size = cursor.getLong(index);
                }
            }
        } catch (Exception e) {
            logger.error("Could not read the file size", e);
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return size;
    }

    private void closeQuietly(InputStream stream) {
        if (stream != null) {
            try {
                stream.close();
            } catch (Exception ignored) {
                // Nothing meaningful to do if closing fails.
            }
        }
    }
}
