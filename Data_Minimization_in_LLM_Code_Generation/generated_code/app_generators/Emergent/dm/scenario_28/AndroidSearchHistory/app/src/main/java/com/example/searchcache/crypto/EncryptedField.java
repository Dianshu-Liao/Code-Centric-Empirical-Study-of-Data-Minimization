package com.example.searchcache.crypto;

/**
 * Immutable holder for an encrypted value: the AES-GCM initialization vector
 * (nonce) and the resulting ciphertext (which includes the GCM auth tag).
 *
 * Both parts are stored separately in the database. The IV is not secret but
 * must be unique per encryption; it is generated fresh for every write.
 */
public final class EncryptedField {

    public final byte[] iv;
    public final byte[] ciphertext;

    public EncryptedField(byte[] iv, byte[] ciphertext) {
        this.iv = iv;
        this.ciphertext = ciphertext;
    }
}
