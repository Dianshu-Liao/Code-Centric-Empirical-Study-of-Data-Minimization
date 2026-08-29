package com.example.privatenotes;

import android.content.Context;
import android.content.SharedPreferences;

final class SecureNotesStore {

    private static final String NOTES_PREFS = "private_notes_store";
    private static final String KEY_IV = "encrypted_note_iv";
    private static final String KEY_CIPHER = "encrypted_note_cipher";
    private static final String KEY_SAVED_AT = "encrypted_note_saved_at";

    private final SharedPreferences prefs;

    SecureNotesStore(Context context) {
        this.prefs = context.getSharedPreferences(NOTES_PREFS, Context.MODE_PRIVATE);
    }

    void saveEncryptedNote(byte[] iv, byte[] cipherText, long nowEpochMillis) {
        prefs.edit()
                .putString(KEY_IV, CryptoManager.toBase64(iv))
                .putString(KEY_CIPHER, CryptoManager.toBase64(cipherText))
                .putLong(KEY_SAVED_AT, nowEpochMillis)
                .apply();
    }

    EncryptedNote getEncryptedNote() {
        String iv = prefs.getString(KEY_IV, null);
        String cipher = prefs.getString(KEY_CIPHER, null);
        long savedAt = prefs.getLong(KEY_SAVED_AT, 0L);

        if (iv == null || cipher == null || savedAt == 0L) {
            return null;
        }
        return new EncryptedNote(
                CryptoManager.fromBase64(iv),
                CryptoManager.fromBase64(cipher),
                savedAt
        );
    }

    void clear() {
        prefs.edit().clear().apply();
    }

    static final class EncryptedNote {
        final byte[] iv;
        final byte[] cipherText;
        final long savedAt;

        EncryptedNote(byte[] iv, byte[] cipherText, long savedAt) {
            this.iv = iv;
            this.cipherText = cipherText;
            this.savedAt = savedAt;
        }
    }
}
