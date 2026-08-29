package com.example.fileprocessor;

import android.content.Context;
import android.net.Uri;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

public class FileProcessorTask implements Runnable {

    private final WeakReference<Context> contextRef;
    private final Uri fileUri;
    private final String fileName;
    private final long fileSize;
    private final OnProcessingListener listener;
    private final AtomicBoolean cancelled = new AtomicBoolean(false);

    public interface OnProcessingListener {
        void onLogEntry(LogEntry entry);
        void onProcessingComplete(ProcessingResult result);
    }

    public static class ProcessingResult {
        public final String fileName;
        public final long fileSizeBytes;
        public final int totalLines;
        public final int nonEmptyLines;
        public final int emptyLines;
        public final String checksum;
        public final long elapsedMs;

        public ProcessingResult(String fileName, long fileSizeBytes, int totalLines,
                                int nonEmptyLines, int emptyLines, String checksum, long elapsedMs) {
            this.fileName = fileName;
            this.fileSizeBytes = fileSizeBytes;
            this.totalLines = totalLines;
            this.nonEmptyLines = nonEmptyLines;
            this.emptyLines = emptyLines;
            this.checksum = checksum;
            this.elapsedMs = elapsedMs;
        }
    }

    public FileProcessorTask(Context context, Uri fileUri, String fileName,
                             long fileSize, OnProcessingListener listener) {
        this.contextRef = new WeakReference<>(context.getApplicationContext());
        this.fileUri = fileUri;
        this.fileName = fileName;
        this.fileSize = fileSize;
        this.listener = listener;
    }

    public void cancel() {
        cancelled.set(true);
    }

    @Override
    public void run() {
        long startTime = System.currentTimeMillis();
        Context context = contextRef.get();
        if (context == null) {
            postLog(new LogEntry("Context no longer available — aborting.", LogEntry.Level.ERROR));
            return;
        }

        postLog(new LogEntry("Processing started: " + fileName, LogEntry.Level.INFO));
        postLog(new LogEntry(
                String.format(Locale.US, "File size: %s", formatBytes(fileSize)),
                LogEntry.Level.INFO));

        postLog(new LogEntry("Reading file contents…", LogEntry.Level.PROGRESS, 0));

        int totalLines = 0;
        int nonEmptyLines = 0;
        int emptyLines = 0;
        long bytesRead = 0;
        StringBuilder contentBuilder = new StringBuilder();

        MessageDigest digest = null;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            postLog(new LogEntry("SHA-256 not available on this device: " + e.getMessage(),
                    LogEntry.Level.ERROR));
            digest = null;
        }

        try (InputStream inputStream = context.getContentResolver().openInputStream(fileUri)) {
            if (inputStream == null) {
                postLog(new LogEntry("Unable to open input stream for " + fileName,
                        LogEntry.Level.ERROR));
                return;
            }

            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(inputStream, StandardCharsets.UTF_8));

            String line;
            int lastReportedProgress = 0;

            while ((line = reader.readLine()) != null) {
                if (cancelled.get()) {
                    postLog(new LogEntry("Processing cancelled by user.", LogEntry.Level.WARNING));
                    return;
                }

                totalLines++;
                bytesRead += line.getBytes(StandardCharsets.UTF_8).length + 1;

                if (line.trim().isEmpty()) {
                    emptyLines++;
                } else {
                    nonEmptyLines++;
                    if (digest != null) {
                        digest.update(line.getBytes(StandardCharsets.UTF_8));
                    }
                }

                contentBuilder.append(line).append('\n');

                int currentProgress = fileSize > 0
                        ? (int) ((bytesRead * 100) / fileSize)
                        : Math.min(totalLines * 5, 99);

                if (currentProgress > lastReportedProgress && currentProgress <= 100) {
                    lastReportedProgress = currentProgress;
                    postLog(new LogEntry(
                            String.format(Locale.US,
                                    "Progress: %d%% — %d lines read (%d non-empty, %d empty)",
                                    currentProgress, totalLines, nonEmptyLines, emptyLines),
                            LogEntry.Level.PROGRESS,
                            currentProgress));
                }
            }

            reader.close();

            postLog(new LogEntry("File read complete.", LogEntry.Level.PROGRESS, 100));

            String checksum = "";
            if (digest != null) {
                byte[] hashBytes = digest.digest();
                StringBuilder hexString = new StringBuilder();
                for (byte b : hashBytes) {
                    hexString.append(String.format("%02x", b));
                }
                checksum = hexString.toString();
                postLog(new LogEntry("SHA-256 checksum: " + checksum, LogEntry.Level.INFO));
            }

            long elapsed = System.currentTimeMillis() - startTime;

            postLog(new LogEntry(
                    String.format(Locale.US,
                            "Summary — Total: %d lines | Non-empty: %d | Empty: %d | Time: %s",
                            totalLines, nonEmptyLines, emptyLines, formatDuration(elapsed)),
                    LogEntry.Level.SUCCESS));

            ProcessingResult result = new ProcessingResult(
                    fileName, fileSize, totalLines, nonEmptyLines, emptyLines, checksum, elapsed);

            postCompletion(result);

        } catch (IOException e) {
            postLog(new LogEntry("I/O error while reading " + fileName + ": " + e.getMessage(),
                    LogEntry.Level.ERROR));
            postLog(new LogEntry("Stack trace: " + getStackTraceString(e),
                    LogEntry.Level.ERROR));
        } catch (SecurityException e) {
            postLog(new LogEntry("Permission denied reading " + fileName + ": " + e.getMessage(),
                    LogEntry.Level.ERROR));
        } catch (Exception e) {
            postLog(new LogEntry("Unexpected error processing " + fileName + ": " + e.getMessage(),
                    LogEntry.Level.ERROR));
            postLog(new LogEntry("Stack trace: " + getStackTraceString(e),
                    LogEntry.Level.ERROR));
        }
    }

    private void postLog(final LogEntry entry) {
        if (listener != null) {
            listener.onLogEntry(entry);
        }
    }

    private void postCompletion(final ProcessingResult result) {
        if (listener != null) {
            listener.onProcessingComplete(result);
        }
    }

    private String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        int exp = (int) (Math.log(bytes) / Math.log(1024));
        String pre = "KMGTPE".charAt(exp - 1) + "";
        return String.format(Locale.US, "%.1f %sB", bytes / Math.pow(1024, exp), pre);
    }

    private String formatDuration(long ms) {
        if (ms < 1000) return ms + " ms";
        double seconds = ms / 1000.0;
        if (seconds < 60) return String.format(Locale.US, "%.1f s", seconds);
        int minutes = (int) (seconds / 60);
        int secs = (int) (seconds % 60);
        return String.format(Locale.US, "%dm %ds", minutes, secs);
    }

    private String getStackTraceString(Exception e) {
        StringBuilder sb = new StringBuilder();
        for (StackTraceElement element : e.getStackTrace()) {
            sb.append("  at ").append(element.toString()).append("\n");
        }
        return sb.toString().trim();
    }
}
