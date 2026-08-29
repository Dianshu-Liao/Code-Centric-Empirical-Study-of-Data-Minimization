package com.example.privatenotes.vault;

import com.example.privatenotes.data.NotesRepository;

import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.Cipher;

/**
 * Holds the decrypted data-encryption-key (DEK) in memory ONLY while the notes
 * screen is open. It is the single source of truth for "is the vault unlocked".
 *
 * The DEK is passed between screens via this in-process singleton, never via an
 * Intent extra, so it is not exposed to the system or other apps.
 *
 * Compliance:
 *  - {@link #lock()} zeroes the key bytes and drops the reference; it is called
 *    from NotesActivity#onPause so no stale authenticated state survives the app
 *    going to the background.
 */
public final class SecureVault {

    private static final SecureVault INSTANCE = new SecureVault();

    private byte[] dek; // null when locked

    private SecureVault() {}

    public static SecureVault get() {
        return INSTANCE;
    }

    public boolean isUnlocked() {
        return dek != null;
    }

    public byte[] dek() {
        return dek;
    }

    /**
     * First-time init: generate a fresh 256-bit DEK, wrap it with the
     * biometric-bound keystore cipher (already authenticated inside a
     * CryptoObject), and persist the wrapped form.
     */
    public void initNewVault(Cipher authenticatedWrapCipher, NotesRepository repo) throws Exception {
        byte[] newDek = new byte[32];
        new SecureRandom().nextBytes(newDek);

        byte[] wrapped = authenticatedWrapCipher.doFinal(newDek);
        byte[] iv = authenticatedWrapCipher.getIV();
        repo.saveWrappedDek(iv, wrapped);

        this.dek = newDek;
    }

    /**
     * Returning users: unwrap the stored DEK with the biometric-authenticated
     * keystore cipher (from the CryptoObject).
     */
    public void unlockExisting(Cipher authenticatedUnwrapCipher, byte[] wrapped) throws Exception {
        this.dek = authenticatedUnwrapCipher.doFinal(wrapped);
    }

    /** Wipe the working key from memory. */
    public void lock() {
        if (dek != null) {
            Arrays.fill(dek, (byte) 0);
            dek = null;
        }
    }
}
