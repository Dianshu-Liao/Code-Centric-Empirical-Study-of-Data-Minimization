package com.privatenotes;

import javax.crypto.Cipher;

/**
 * Thread-safe in-memory holder for the biometric-authenticated Cipher.
 * The cipher is only valid for the duration of the session and is
 * never persisted to disk.
 *
 * Cleared when the user exits NotesActivity or the session ends.
 */
public class CipherHolder {

    private static volatile Cipher cipher;

    private CipherHolder() {
        // no instantiation
    }

    public static void setCipher(Cipher c) {
        cipher = c;
    }

    public static Cipher getCipher() {
        return cipher;
    }

    public static void clear() {
        cipher = null;
    }
}
