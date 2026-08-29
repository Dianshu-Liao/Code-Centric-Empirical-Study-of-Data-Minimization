package com.example.privatenotes.data;

import android.content.Context;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

public class NoteStorage {

    private static final String FILE_NAME = "note.enc";
    private final Context appContext;

    public NoteStorage(Context context) {
        this.appContext = context.getApplicationContext();
    }

    public void saveEncryptedNote(byte[] encrypted) throws Exception {
        File file = new File(appContext.getFilesDir(), FILE_NAME);
        try (FileOutputStream fos = new FileOutputStream(file, false)) {
            fos.write(encrypted != null ? encrypted : new byte[0]);
            fos.flush();
        }
    }

    public byte[] loadEncryptedNote() throws Exception {
        File file = new File(appContext.getFilesDir(), FILE_NAME);
        if (!file.exists()) return null;

        long len = file.length();
        if (len <= 0) return new byte[0];
        if (len > Integer.MAX_VALUE) throw new IllegalStateException("File too large");

        byte[] data = new byte[(int) len];
        try (FileInputStream fis = new FileInputStream(file)) {
            int read = 0;
            while (read < data.length) {
                int r = fis.read(data, read, data.length - read);
                if (r == -1) break;
                read += r;
            }
            if (read != data.length) throw new IllegalStateException("Failed to read file");
        }
        return data;
    }

    public void clear() {
        File file = new File(appContext.getFilesDir(), FILE_NAME);
        //noinspection ResultOfMethodCallIgnored
        file.delete();
    }
}
