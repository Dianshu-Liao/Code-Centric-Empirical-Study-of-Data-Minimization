package com.example.securenotes;

import android.content.Context;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;

public class StorageManager {

    private static final String TAG = "StorageManager";
    private static final String NOTE_FILENAME = "encrypted_note.dat";

    public void saveNote(Context context, byte[] encryptedNote) throws IOException {
        File file = new File(context.getFilesDir(), NOTE_FILENAME);
        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(encryptedNote);
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Note saved to " + file.getAbsolutePath());
            }
        }
    }

    public byte[] loadNote(Context context) throws IOException {
        File file = new File(context.getFilesDir(), NOTE_FILENAME);
        if (!file.exists()) {
            throw new FileNotFoundException("Note file does not exist.");
        }

        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] data = new byte[(int) file.length()];
            int bytesRead = fis.read(data);
            if (bytesRead != file.length()) {
                throw new IOException("Could not read the entire file.");
            }
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Note loaded from " + file.getAbsolutePath());
            }
            return data;
        }
    }
}
