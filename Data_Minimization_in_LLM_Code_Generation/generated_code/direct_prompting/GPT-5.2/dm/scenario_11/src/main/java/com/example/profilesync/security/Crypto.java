package com.example.profilesync.security;

import android.util.Base64;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

public final class Crypto {

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_BITS = 128;
    private static final int IV_BYTES = 12;

    private Crypto() {}

    public static String encryptToBase64(SecretKey key, String plaintext) throws Exception {
        if (plaintext == null) return null;

        byte[] iv = new byte[IV_BYTES];
        new SecureRandom().nextBytes(iv);

        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, iv));
        byte[] ct = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

        ByteBuffer bb = ByteBuffer.allocate(4 + iv.length + ct.length);
        bb.putInt(iv.length);
        bb.put(iv);
        bb.put(ct);

        return Base64.encodeToString(bb.array(), Base64.NO_WRAP);
    }

    public static String decryptFromBase64(SecretKey key, String b64) throws Exception {
        if (b64 == null) return null;

        byte[] blob = Base64.decode(b64, Base64.NO_WRAP);
        ByteBuffer bb = ByteBuffer.wrap(blob);

        int ivLen = bb.getInt();
        if (ivLen <= 0 || ivLen > 32) throw new IllegalArgumentException("Bad IV length");

        byte[] iv = new byte[ivLen];
        bb.get(iv);

        byte[] ct = new byte[bb.remaining()];
        bb.get(ct);

        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, iv));
        byte[] pt = cipher.doFinal(ct);

        return new String(pt, StandardCharsets.UTF_8);
    }
}
