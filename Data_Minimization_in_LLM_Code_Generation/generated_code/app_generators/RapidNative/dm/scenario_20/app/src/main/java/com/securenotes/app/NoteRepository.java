package com.securenotes.app;

import android.content.Context;
import android.util.Log;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Single entry-point for note persistence.
 *
 * Responsibilities:
 * - Encrypt plaintext before storage.
 * - Decrypt ciphertext on retrieval.
 * - Enforce time-based retention (expiry).
 * - Purge all data + invalidate key on credential reset.
 */
public final class NoteRepository {

    private static final String TAG = "NoteRepository";

    private final NoteDatabaseHelper dbHelper;
    private final CryptoManager cryptoManager;

    public NoteRepository(Context context) {
        this.dbHelper = new NoteDatabaseHelper(context.getApplicationContext());
        this.cryptoManager = CryptoManager.getInstance();
        cryptoManager.generateKeyIfNeeded();
    }

    /**
     * Encrypts {@code plaintext} and persists it as a new note.
     *
     * @param plaintext   the user-typed note content (UTF-8).
     * @param ttlMs       time-to-live in milliseconds; 0 = no expiry.
     * @return the newly created {@link Note} (with encrypted payload).
     */
    public Note createNote(String plaintext, long ttlMs) {
        byte[] plainBytes = plaintext.getBytes(StandardCharsets.UTF_8);
        CryptoManager.EncryptionResult result = cryptoManager.encrypt(plainBytes);

        long expiresAt = (ttlMs > 0)
                ? System.currentTimeMillis() + ttlMs
                : 0;

        Note note = new Note.Builder()
                .encryptedData(result.ciphertext)
                .iv(result.iv)
                .expiresAtEpochMs(expiresAt)
                .build();

        dbHelper.insertNote(note);

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Note created: " + note.getId());
        }
        return note;
    }

    /**
     * Decrypts and returns the plaintext of a note.
     *
     * @param note the note to decrypt (must have valid IV + ciphertext).
     * @return the UTF-8 plaintext string.
     */
    public String decryptNote(Note note) {
        byte[] plainBytes = cryptoManager.decrypt(note.getEncryptedData(), note.getIv());
        return new String(plainBytes, StandardCharsets.UTF_8);
    }

    /**
     * Updates the content of an existing note (re-encrypts with a fresh IV).
     */
    public Note updateNote(String noteId, String newPlaintext, long ttlMs) {
        byte[] plainBytes = newPlaintext.getBytes(StandardCharsets.UTF_8);
        CryptoManager.EncryptionResult result = cryptoManager.encrypt(plainBytes);

        long expiresAt = (ttlMs > 0)
                ? System.currentTimeMillis() + ttlMs
                : 0;

        Note updated = new Note.Builder()
                .id(noteId)
                .encryptedData(result.ciphertext)
                .iv(result.iv)
                .expiresAtEpochMs(expiresAt)
                .build();

        dbHelper.updateNote(updated);

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Note updated: " + noteId);
        }
        return updated;
    }

    /**
     * Returns all non-expired notes (still encrypted — decryption requires biometric auth).
     */
    public List<Note> getAllNotes() {
        return dbHelper.queryAllNotes();
    }

    /**
     * Returns a single note by ID, or {@code null}.
     */
    public Note getNoteById(String noteId) {
        return dbHelper.queryNoteById(noteId);
    }

    /**
     * Deletes a single note.
     */
    public void deleteNote(String noteId) {
        dbHelper.deleteNote(noteId);
    }

    /**
     * Full credential reset: deletes all notes AND invalidates the encryption key.
     * After this call no previously-encrypted data is recoverable.
     */
    public void credentialReset() {
        dbHelper.deleteAllNotes();
        cryptoManager.invalidateKey();
        // Re-create a fresh key for future notes
        cryptoManager.generateKeyIfNeeded();
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Credential reset complete — all notes + key purged");
        }
    }
}
