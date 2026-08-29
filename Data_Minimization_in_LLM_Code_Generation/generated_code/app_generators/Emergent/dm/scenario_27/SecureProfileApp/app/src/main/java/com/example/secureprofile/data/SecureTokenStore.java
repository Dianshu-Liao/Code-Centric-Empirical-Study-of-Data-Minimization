package com.example.secureprofile.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.secureprofile.crypto.CryptoManager;
import com.example.secureprofile.model.AuthToken;

import javax.crypto.Cipher;

/**
 * Persists a single, short-lived auth token as AES-GCM ciphertext.
 *
 *  - The plaintext token is never written to disk.
 *  - Encryption/decryption use a Cipher unlocked by BiometricPrompt (CryptoObject),
 *    so the token key is only usable after live user verification.
 *  - An absolute expiry is stored; expired tokens are purged on read.
 *  - clear() supports logout / credential-reset cleanup.
 */
public final class SecureTokenStore {

    // File name is referenced by backup rules to exclude it from backups.
    public static final String PREFS_NAME = "secure_token_store";

    private static final String K_TOKEN = "t_ct";
    private static final String K_IV = "t_iv";
    private static final String K_EXPIRY = "t_exp";

    private final SharedPreferences prefs;

    public SecureTokenStore(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public boolean hasToken() {
        return prefs.contains(K_TOKEN) && prefs.contains(K_IV);
    }

    /** IV needed to build the decrypt Cipher BEFORE prompting for biometrics. */
    public byte[] getStoredIv() {
        String iv = prefs.getString(K_IV, null);
        return iv == null ? null : CryptoManager.fromBase64(iv);
    }

    /** Encrypts and stores the token using an already-authenticated Cipher. */
    public void persistToken(Cipher authenticatedCipher, AuthToken token) throws Exception {
        byte[] cipherText = authenticatedCipher.doFinal(token.getValue().getBytes("UTF-8"));
        prefs.edit()
                .putString(K_IV, CryptoManager.toBase64(authenticatedCipher.getIV()))
                .putString(K_TOKEN, CryptoManager.toBase64(cipherText))
                .putLong(K_EXPIRY, token.getExpiresAtEpochMillis())
                .apply();
    }

    /**
     * Decrypts and returns the token, or null if none/expired. Expired tokens are
     * purged immediately (time-based retention).
     */
    public AuthToken readToken(Cipher authenticatedCipher) throws Exception {
        long expiry = prefs.getLong(K_EXPIRY, 0L);
        if (expiry == 0L || System.currentTimeMillis() >= expiry) {
            clear();
            return null;
        }
        String cipherTextB64 = prefs.getString(K_TOKEN, null);
        if (cipherTextB64 == null) {
            return null;
        }
        byte[] plain = authenticatedCipher.doFinal(CryptoManager.fromBase64(cipherTextB64));
        return new AuthToken(new String(plain, "UTF-8"), expiry);
    }

    /** Removes the cached token on logout / account deletion / credential reset. */
    public void clear() {
        prefs.edit()
                .remove(K_TOKEN)
                .remove(K_IV)
                .remove(K_EXPIRY)
                .apply();
    }
}
