package com.example.fileprocessor;

import android.content.Context;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;
import androidx.documentfile.provider.DocumentFile;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Processes imported files on a worker thread, emitting progress and error
 * events through {@link ProcessingCallback}.
 *
 * <p>Design rules enforced:
 * <ul>
 *   <li>File content is never written to the log buffer.</li>
 *   <li>All I/O errors are surfaced through the callback — never silently swallowed.</li>
 *   <li>Progress is reported as a 0–100 integer.</li>
 *   <li>Processing results are stored in app-private internal storage only.</li>
 * </ul>
 */
public final class FileProcessor {

    private static final String TAG = "FileProcessor";
    private static final int BUFFER_SIZE = 8192;

    private final Context context;
    @NonNull
    private final ProcessingCallback callback;

    public interface ProcessingCallback {
        /** Called when a new processing stage begins. */
        void onProgress(@NonNull String stage, int percentComplete);

        /** Called when processing completes successfully. */
        void onSuccess(@NonNull File outputFile);

        /** Called when an unrecoverable error occurs. */
        void onError(@NonNull String message);
    }

    public FileProcessor(@NonNull Context context, @NonNull ProcessingCallback callback) {
        this.context = context.getApplicationContext();
        this.callback = callback;
    }

    // ── Public entry points ─────────────────────────────────────────────

    /**
     * Process a file identified by a content {@link Uri} (SAF).
     * The file is read, transformed, and written to app-private storage.
     */
    @WorkerThread
    public void processUri(@NonNull Uri uri) {
        LogManager.progress(TAG, "Processing URI — stage: start");
        callback.onProgress("Opening file", 0);

        DocumentFile docFile = DocumentFile.fromSingleUri(context, uri);
        if (docFile == null || !docFile.exists()) {
            String msg = "File not found or inaccessible";
            LogManager.error(TAG, msg, null);
            callback.onError(msg);
            return;
        }

        String fileName = docFile.getName();
        if (fileName == null) {
            fileName = "imported_file";
        }

        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) {
                String msg = "Could not open input stream for: " + safeName(fileName);
                LogManager.error(TAG, msg, null);
                callback.onError(msg);
                return;
            }

            callback.onProgress("Reading file", 15);
            LogManager.progress(TAG, "Reading file: " + safeName(fileName));

            String content = readFully(in);
            callback.onProgress("Processing content", 40);
            LogManager.progress(TAG, "Processing " + content.length() + " characters");

            String processed = transform(content);
            callback.onProgress("Writing output", 75);

            File outputFile = writeOutput(fileName, processed);
            callback.onProgress("Complete", 100);
            LogManager.fileProgress(TAG, outputFile, 100);
            callback.onSuccess(outputFile);

        } catch (IOException e) {
            String msg = "I/O error processing " + safeName(fileName);
            LogManager.error(TAG, msg, e);
            callback.onError(msg + ": " + e.getMessage());
        } catch (SecurityException e) {
            String msg = "Permission denied reading " + safeName(fileName);
            LogManager.error(TAG, msg, e);
            callback.onError(msg);
        }
    }

    /**
     * Process a file already on disk (app-internal path).
     */
    @WorkerThread
    public void processFile(@NonNull File inputFile) {
        LogManager.progress(TAG, "Processing file — stage: start");
        callback.onProgress("Opening file", 0);

        if (!inputFile.exists() || !inputFile.canRead()) {
            String msg = "File not found or not readable";
            LogManager.error(TAG, msg, null);
            callback.onError(msg);
            return;
        }

        try {
            callback.onProgress("Reading file", 15);
            String content = readFile(inputFile);
            callback.onProgress("Processing content", 40);

            String processed = transform(content);
            callback.onProgress("Writing output", 75);

            File outputFile = writeOutput(inputFile.getName(), processed);
            callback.onProgress("Complete", 100);
            LogManager.fileProgress(TAG, outputFile, 100);
            callback.onSuccess(outputFile);

        } catch (IOException e) {
            String msg = "I/O error processing " + inputFile.getName();
            LogManager.error(TAG, msg, e);
            callback.onError(msg + ": " + e.getMessage());
        }
    }

    // ── Internal helpers ────────────────────────────────────────────────

    @NonNull
    private String readFully(@NonNull InputStream in) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(in, StandardCharsets.UTF_8), BUFFER_SIZE)) {
            char[] buf = new char[BUFFER_SIZE];
            int charsRead;
            int totalChars = 0;
            while ((charsRead = reader.read(buf)) != -1) {
                sb.append(buf, 0, charsRead);
                totalChars += charsRead;
                int pct = 15 + (int) ((totalChars / (float) (totalChars + BUFFER_SIZE)) * 25);
                callback.onProgress("Reading file", Math.min(pct, 38));
            }
        }
        return sb.toString();
    }

    @NonNull
    private String readFile(@NonNull File file) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        new java.io.FileInputStream(file), StandardCharsets.UTF_8), BUFFER_SIZE)) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
        }
        return sb.toString();
    }

    /**
     * Core transformation logic.  Replace with domain-specific processing.
     * Current implementation performs basic normalization:
     * - Trim trailing whitespace
     * - Normalize line endings to LF
     */
    @NonNull
    private String transform(@NonNull String raw) {
        // Normalize line endings to LF only
        String normalized = raw.replace("\r\n", "\n").replace('\r', '\n');
        // Trim trailing whitespace from each line
        String[] lines = normalized.split("\n", -1);
        StringBuilder sb = new StringBuilder(normalized.length());
        for (int i = 0; i < lines.length; i++) {
            sb.append(stripTrailing(lines[i]));
            if (i < lines.length - 1) {
                sb.append('\n');
            }
        }
        return sb.toString();
    }

    @NonNull
    private static String stripTrailing(@NonNull String s) {
        int end = s.length();
        while (end > 0 && Character.isWhitespace(s.charAt(end - 1))) {
            end--;
        }
        return s.substring(0, end);
    }

    @NonNull
    private File writeOutput(@NonNull String originalName,
                             @NonNull String content) throws IOException {
        File outputDir = new File(context.getFilesDir(), "processed_output");
        if (!outputDir.exists() && !outputDir.mkdirs()) {
            throw new IOException("Cannot create output directory");
        }
        String baseName = originalName;
        int dot = baseName.lastIndexOf('.');
        if (dot > 0) {
            baseName = baseName.substring(0, dot);
        }
        File outputFile = new File(outputDir, baseName + "_processed.txt");

        try (OutputStreamWriter writer = new OutputStreamWriter(
                new FileOutputStream(outputFile), StandardCharsets.UTF_8)) {
            writer.write(content);
            writer.flush();
        }
        LogManager.progress(TAG, "Output written to: " + outputFile.getName());
        return outputFile;
    }

    /**
     * Return only the base name; the full path is never exposed in logs.
     */
    @NonNull
    private static String safeName(@NonNull String name) {
        int lastSep = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        return lastSep >= 0 ? name.substring(lastSep + 1) : name;
    }

    /**
     * Delete all processed output files (called on logout / retention cleanup).
     */
    public void cleanupOutputs() {
        File outputDir = new File(context.getFilesDir(), "processed_output");
        if (outputDir.isDirectory()) {
            File[] files = outputDir.listFiles();
            if (files != null) {
                for (File f : files) {
                    boolean deleted = f.delete();
                    if (BuildConfig.DEBUG) {
                        LogManager.verbose(TAG, "Cleanup " + f.getName()
                                + " — " + (deleted ? "deleted" : "failed"));
                    }
                }
            }
        }
    }
}
