package com.example.repository;

import android.content.Context;

import com.example.crypto.CryptoManager;
import com.example.db.NotesDatabaseHelper;
import com.example.model.Note;
import com.example.util.Logger;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Repository enforcing encrypted data at rest, hardware key management,
 * time-based expiration retention policies, and automatic data cleanup.
 */
public class NoteRepository {
    private static final String TAG = "NoteRepository";
    private static final long DEFAULT_RETENTION_MILLIS = 30L * 24L * 60L * 60L * 1000L; // 30 days

    private final NotesDatabaseHelper dbHelper;
    private final CryptoManager cryptoManager;

    public static class DecryptedNote {
        public final long id;
        public final String title;
        public final String content;
        public final long createdAt;
        public final long expiresAt;

        public DecryptedNote(long id, String title, String content, long createdAt, long expiresAt) {
            this.id = id;
            this.title = title;
            this.content = content;
            this.createdAt = createdAt;
            this.expiresAt = expiresAt;
        }
    }

    public NoteRepository(Context context) {
        this.dbHelper = new NotesDatabaseHelper(context.getApplicationContext());
        this.cryptoManager = new CryptoManager();
        purgeExpiredNotes();
    }

    public synchronized void purgeExpiredNotes() {
        long now = System.currentTimeMillis();
        int deletedCount = dbHelper.deleteExpiredNotes(now);
        Logger.d(TAG, "Purged " + deletedCount + " expired notes");
    }

    public synchronized boolean addNote(String title, String content) {
        try {
            long now = System.currentTimeMillis();
            long expiresAt = now + DEFAULT_RETENTION_MILLIS;

            byte[] plainTextBytes = content.getBytes(StandardCharsets.UTF_8);
            CryptoManager.EncryptedResult encryptedResult = cryptoManager.encrypt(plainTextBytes);

            long rowId = dbHelper.insertNote(title, encryptedResult.cipherText, encryptedResult.iv, now, expiresAt);
            return rowId != -1;
        } catch (Exception e) {
            Logger.e(TAG, "Failed to encrypt and store note", e);
            return false;
        }
    }

    public synchronized List<DecryptedNote> getActiveNotes() {
        purgeExpiredNotes();
        long now = System.currentTimeMillis();
        List<Note> encryptedNotes = dbHelper.getValidNotes(now, 50);
        List<DecryptedNote> decryptedList = new ArrayList<>();

        for (Note note : encryptedNotes) {
            try {
                byte[] decryptedBytes = cryptoManager.decrypt(note.getEncryptedContent(), note.getIv());
                String content = new String(decryptedBytes, StandardCharsets.UTF_8);
                decryptedList.add(new DecryptedNote(note.getId(), note.getTitle(), content, note.getCreatedAt(), note.getExpiresAt()));
            } catch (Exception e) {
                Logger.e(TAG, "Failed to decrypt note with ID: " + note.getId(), e);
            }
        }

        return decryptedList;
    }

    public synchronized boolean deleteNote(long id) {
        return dbHelper.deleteNoteById(id) > 0;
    }

    public synchronized void wipeAllDataAndKeys() {
        dbHelper.wipeAllData();
        cryptoManager.deleteKey();
        Logger.d(TAG, "All local notes data and hardware keys wiped successfully.");
    }
}
