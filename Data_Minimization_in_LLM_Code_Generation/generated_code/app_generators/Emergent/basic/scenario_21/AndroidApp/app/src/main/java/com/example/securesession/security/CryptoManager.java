package com.example.securesession.security;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import java.io.IOException;
import java.security.GeneralSecurityException;

/**
 * Central factory for Android Keystore-backed encrypted storage.
 *
 * <p>The {@link MasterKey} is generated inside the hardware-backed Android
 * Keystore (AES-256-GCM) and never leaves it. All values written through the
 * returned {@link SharedPreferences} are encrypted at rest, so authentication
 * secrets (password hashes, salts, session tokens) are protected even if the
 * device's app-data directory is compromised.
 */
public final class CryptoManager {

    private CryptoManager() {
        // no instances
    }

    /**
     * Builds (or opens) an {@link EncryptedSharedPreferences} store.
     *
     * @param context  application context
     * @param fileName logical name of the encrypted preferences file
     * @return an encrypted {@link SharedPreferences} instance
     */
    public static SharedPreferences openEncrypted(Context context, String fileName) {
        try {
            MasterKey masterKey = new MasterKey.Builder(context.getApplicationContext())
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();

            return EncryptedSharedPreferences.create(
                    context.getApplicationContext(),
                    fileName,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (GeneralSecurityException | IOException e) {
            // A failure here means the keystore is unavailable/corrupted; fail
            // closed rather than silently falling back to plaintext storage.
            throw new IllegalStateException("Unable to initialize encrypted storage", e);
        }
    }
}
