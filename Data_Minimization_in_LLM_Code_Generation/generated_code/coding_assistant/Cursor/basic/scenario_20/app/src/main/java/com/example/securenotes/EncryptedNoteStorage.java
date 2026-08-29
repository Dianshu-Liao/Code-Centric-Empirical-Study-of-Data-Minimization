package com.example.securenotes;

import android.content.Context;
import android.content.SharedPreferences;

public class EncryptedNoteStorage {
    private static final String PREFS_NAME = "secure_note_prefs";
    private static final String KEY_IV = "note_iv";
    private static final String KEY_CIPHER_TEXT = "note_cipher_text";

    private final SharedPreferences sharedPreferences;

    public EncryptedNoteStorage(Context context) {
        this.sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void save(NoteCryptoManager.EncryptedPayload payload) {
        sharedPreferences.edit()
                .putString(KEY_IV, payload.ivBase64)
                .putString(KEY_CIPHER_TEXT, payload.cipherTextBase64)
                .apply();
    }

    public NoteCryptoManager.EncryptedPayload load() {
        String iv = sharedPreferences.getString(KEY_IV, null);
        String cipherText = sharedPreferences.getString(KEY_CIPHER_TEXT, null);
        if (iv == null || cipherText == null) {
            return null;
        }
        return new NoteCryptoManager.EncryptedPayload(iv, cipherText);
    }

    public void clear() {
        sharedPreferences.edit()
                .remove(KEY_IV)
                .remove(KEY_CIPHER_TEXT)
                .apply();
    }
}
