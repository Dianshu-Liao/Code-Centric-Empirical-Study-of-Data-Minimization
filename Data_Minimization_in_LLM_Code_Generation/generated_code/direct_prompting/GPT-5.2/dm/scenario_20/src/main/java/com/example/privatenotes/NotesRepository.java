package com.example.privatenotes;

import android.content.Context;

public class NotesRepository {

    // Retention policy: expire notes after 7 days.
    private static final long RETENTION_MS = 7L * 24L * 60L * 60L * 1000L;

    private final NotesDbHelper db;
    private final CryptoManager crypto;

    public NotesRepository(Context context) {
        this.db = new NotesDbHelper(context.getApplicationContext());
        this.crypto = new CryptoManager();
    }

    public void saveNote(String plaintext) throws Exception {
        cleanupExpired();
        CryptoManager.EncryptedPayload payload = crypto.encrypt(plaintext.getBytes("UTF-8"));
        long now = System.currentTimeMillis();
        db.insertNote(payload.ciphertext, payload.iv, now, now + RETENTION_MS);
    }

    public String loadLatestNote() throws Exception {
        cleanupExpired();
        NotesDbHelper.NoteRecord rec = db.getLatestNote();
        if (rec == null) return null;
        byte[] pt = crypto.decrypt(rec.ciphertext, rec.iv);
        return new String(pt, "UTF-8");
    }

    public void deleteAllNotes() {
        db.deleteAll();
    }

    private void cleanupExpired() {
        db.deleteExpired(System.currentTimeMillis());
    }
}
