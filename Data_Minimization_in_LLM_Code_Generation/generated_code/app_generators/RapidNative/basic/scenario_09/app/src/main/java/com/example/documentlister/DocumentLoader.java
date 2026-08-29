package com.example.documentlister;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Environment;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class DocumentLoader {

    private final Context context;

    private static final String[] PROJECTION = {
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.DATA,
            MediaStore.Files.FileColumns.SIZE,
            MediaStore.Files.FileColumns.DATE_MODIFIED,
            MediaStore.Files.FileColumns.MIME_TYPE
    };

    private static final String SELECTION = MediaStore.Files.FileColumns.MIME_TYPE + " IS NOT NULL";

    public DocumentLoader(Context context) {
        this.context = context.getApplicationContext();
    }

    public List<DocumentItem> loadDocuments() {
        List<DocumentItem> documents = new ArrayList<>();
        documents.addAll(queryMediaStore());
        documents.addAll(scanPublicDirectories());

        Collections.sort(documents, Comparator.comparingLong(DocumentItem::getLastModified).reversed());

        return documents;
    }

    private List<DocumentItem> queryMediaStore() {
        List<DocumentItem> items = new ArrayList<>();

        Uri uri = MediaStore.Files.getContentUri("external");

        Cursor cursor = null;
        try {
            cursor = context.getContentResolver().query(
                    uri,
                    PROJECTION,
                    SELECTION,
                    null,
                    MediaStore.Files.FileColumns.DATE_MODIFIED + " DESC"
            );

            if (cursor != null && cursor.moveToFirst()) {
                int nameIdx = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME);
                int dataIdx = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATA);
                int sizeIdx = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE);
                int dateIdx = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_MODIFIED);
                int mimeIdx = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MIME_TYPE);

                do {
                    String name = cursor.getString(nameIdx);
                    String path = cursor.getString(dataIdx);
                    long size = cursor.getLong(sizeIdx);
                    long modified = cursor.getLong(dateIdx) * 1000L;
                    String mime = cursor.getString(mimeIdx);

                    if (mime != null && isDocument(mime)) {
                        items.add(new DocumentItem(name, path, size, modified, mime));
                    }
                } while (cursor.moveToNext() && items.size() < 200);
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (cursor != null) cursor.close();
        }

        return items;
    }

    private List<DocumentItem> scanPublicDirectories() {
        List<DocumentItem> items = new ArrayList<>();
        File downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        File documents = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS);

        scanDirectory(downloads, items);
        scanDirectory(documents, items);

        return items;
    }

    private void scanDirectory(File dir, List<DocumentItem> items) {
        if (dir == null || !dir.exists() || !dir.isDirectory()) return;

        File[] files = dir.listFiles();
        if (files == null) return;

        for (File file : files) {
            if (file.isFile() && items.size() < 200) {
                String name = file.getName();
                String path = file.getAbsolutePath();
                long size = file.length();
                long modified = file.lastModified();
                String mime = guessMimeType(name);

                boolean duplicate = false;
                for (DocumentItem item : items) {
                    if (item.getPath() != null && item.getPath().equals(path)) {
                        duplicate = true;
                        break;
                    }
                }

                if (!duplicate) {
                    items.add(new DocumentItem(name, path, size, modified, mime));
                }
            }
        }
    }

    private boolean isDocument(String mimeType) {
        if (mimeType == null) return false;

        return mimeType.startsWith("application/pdf")
                || mimeType.startsWith("application/msword")
                || mimeType.startsWith("application/vnd.openxmlformats-officedocument.wordprocessingml")
                || mimeType.startsWith("application/vnd.openxmlformats-officedocument.spreadsheetml")
                || mimeType.startsWith("application/vnd.openxmlformats-officedocument.presentationml")
                || mimeType.startsWith("application/vnd.ms-")
                || mimeType.startsWith("text/")
                || mimeType.startsWith("application/zip")
                || mimeType.startsWith("application/x-rar")
                || mimeType.startsWith("application/gzip")
                || mimeType.startsWith("application/x-7z");
    }

    private String guessMimeType(String fileName) {
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".pdf")) return "application/pdf";
        if (lower.endsWith(".doc")) return "application/msword";
        if (lower.endsWith(".docx")) return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        if (lower.endsWith(".xls")) return "application/vnd.ms-excel";
        if (lower.endsWith(".xlsx")) return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
        if (lower.endsWith(".ppt")) return "application/vnd.ms-powerpoint";
        if (lower.endsWith(".pptx")) return "application/vnd.openxmlformats-officedocument.presentationml.presentation";
        if (lower.endsWith(".txt") || lower.endsWith(".log") || lower.endsWith(".csv"))
            return "text/plain";
        if (lower.endsWith(".zip")) return "application/zip";
        if (lower.endsWith(".rar")) return "application/x-rar-compressed";
        if (lower.endsWith(".7z")) return "application/x-7z-compressed";
        if (lower.endsWith(".gz")) return "application/gzip";
        if (lower.endsWith(".html") || lower.endsWith(".htm")) return "text/html";
        if (lower.endsWith(".xml")) return "text/xml";

        return "application/octet-stream";
    }
}
