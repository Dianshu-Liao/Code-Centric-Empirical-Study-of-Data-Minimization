package com.example.taskmanager.security;

import android.content.Context;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;

/**
 * Envelope-encryption vault.
 *
 * A random 256-bit data-encryption key (DEK) is generated once and stored ONLY
 * in wrapped (encrypted) form, sealed by the AndroidKeyStore master key. The
 * plaintext DEK is never written to disk; it is recovered into a transient
 * {@link Session} only after a live biometric unlock authorizes the wrapping
 * cipher.
 *
 * On-disk format of {@code vault.bin}:  [ivLen:1][iv][wrappedDek]
 */
public final class SecretVault {

    private static final String FILE_NAME = "vault.bin";
    private static final int DEK_BYTES = 32; // 256-bit

    private SecretVault() {}

    public static boolean exists(Context ctx) {
        return new File(ctx.getFilesDir(), FILE_NAME).exists();
    }

    /**
     * First-time provisioning. {@code authorizedEncryptCipher} must already be
     * authorized by BiometricPrompt (CryptoObject) before this is called.
     */
    public static void setup(Context ctx, Cipher authorizedEncryptCipher)
            throws GeneralSecurityException, IOException {
        byte[] dek = new byte[DEK_BYTES];
        new SecureRandom().nextBytes(dek);
        try {
            byte[] iv = authorizedEncryptCipher.getIV();
            byte[] wrapped = authorizedEncryptCipher.doFinal(dek);
            persist(ctx, iv, wrapped);
            Session.setDek(new SecretKeySpec(dek, "AES"));
        } finally {
            Arrays.fill(dek, (byte) 0);
        }
    }

    /**
     * Builds the DECRYPT cipher (seeded with the stored wrapping IV) that must
     * be handed to BiometricPrompt as a CryptoObject before {@link #unlock}.
     */
    public static Cipher buildUnlockCipher(Context ctx)
            throws GeneralSecurityException, IOException {
        byte[][] parts = read(ctx);
        return CryptoManager.getDecryptCipher(parts[0]);
    }

    /**
     * Completes unlock using the biometric-authorized decrypt cipher, restoring
     * the DEK into the session.
     */
    public static void unlock(Context ctx, Cipher authorizedDecryptCipher)
            throws GeneralSecurityException, IOException {
        byte[][] parts = read(ctx);
        byte[] dek = authorizedDecryptCipher.doFinal(parts[1]);
        try {
            Session.setDek(new SecretKeySpec(dek, "AES"));
        } finally {
            Arrays.fill(dek, (byte) 0);
        }
    }

    /** Removes the wrapped-key file (reset / re-provision). */
    public static void wipe(Context ctx) {
        File f = new File(ctx.getFilesDir(), FILE_NAME);
        if (f.exists()) {
            // Best-effort: overwrite then delete.
            try (FileOutputStream fos = new FileOutputStream(f)) {
                fos.write(new byte[(int) Math.max(f.length(), 1)]);
                fos.flush();
            } catch (IOException ignored) {
                // Fall through to delete.
            }
            //noinspection ResultOfMethodCallIgnored
            f.delete();
        }
    }

    private static void persist(Context ctx, byte[] iv, byte[] wrapped) throws IOException {
        File f = new File(ctx.getFilesDir(), FILE_NAME);
        try (FileOutputStream fos = new FileOutputStream(f)) {
            fos.write(iv.length);
            fos.write(iv);
            fos.write(wrapped);
            fos.flush();
        }
    }

    private static byte[][] read(Context ctx) throws IOException {
        File f = new File(ctx.getFilesDir(), FILE_NAME);
        try (FileInputStream fis = new FileInputStream(f)) {
            int ivLen = fis.read();
            if (ivLen <= 0) {
                throw new IOException("Corrupt vault");
            }
            byte[] iv = new byte[ivLen];
            readFully(fis, iv);

            ByteArrayOutputStream rest = new ByteArrayOutputStream();
            byte[] buf = new byte[256];
            int n;
            while ((n = fis.read(buf)) != -1) {
                rest.write(buf, 0, n);
            }
            return new byte[][]{iv, rest.toByteArray()};
        }
    }

    private static void readFully(FileInputStream fis, byte[] dst) throws IOException {
        int off = 0;
        while (off < dst.length) {
            int r = fis.read(dst, off, dst.length - off);
            if (r == -1) throw new IOException("Unexpected EOF");
            off += r;
        }
    }
}
