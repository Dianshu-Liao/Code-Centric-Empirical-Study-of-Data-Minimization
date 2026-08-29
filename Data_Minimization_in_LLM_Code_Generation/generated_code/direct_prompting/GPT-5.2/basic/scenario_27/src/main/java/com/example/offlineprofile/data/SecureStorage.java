package com.example.offlineprofile.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

public class SecureStorage {

    private static final String PREFS_NAME = "secure_storage_v1";
    private static final String KEY_ALIAS = "offline_profile_aes_key_v1";

    private static final String K_PROFILE = "profile_json";
    private static final String K_TOKEN = "token_json";

    private final SharedPreferences prefs;

    public SecureStorage(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public boolean saveProfile(Profile profile) {
        try {
            JSONObject obj = new JSONObject();
            obj.put("userId", profile.userId);
            obj.put("name", profile.name);
            obj.put("email", profile.email);
            String enc = encryptToBase64(obj.toString());
            prefs.edit().putString(K_PROFILE, enc).apply();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public Profile loadProfile() {
        String enc = prefs.getString(K_PROFILE, null);
        if (enc == null) return null;
        try {
            String json = decryptFromBase64(enc);
            JSONObject obj = new JSONObject(json);
            return new Profile(
                    obj.optString("userId", ""),
                    obj.optString("name", ""),
                    obj.optString("email", "")
            );
        } catch (Exception e) {
            return null;
        }
    }

    public boolean saveAuthToken(AuthToken token) {
        try {
            JSONObject obj = new JSONObject();
            obj.put("accessToken", token.accessToken);
            obj.put("refreshToken", token.refreshToken);
            obj.put("savedAtEpochMs", token.savedAtEpochMs);
            String enc = encryptToBase64(obj.toString());
            prefs.edit().putString(K_TOKEN, enc).apply();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public AuthToken loadAuthToken() {
        String enc = prefs.getString(K_TOKEN, null);
        if (enc == null) return null;
        try {
            String json = decryptFromBase64(enc);
            JSONObject obj = new JSONObject(json);
            return new AuthToken(
                    obj.optString("accessToken", ""),
                    obj.optString("refreshToken", ""),
                    obj.optLong("savedAtEpochMs", 0L)
            );
        } catch (Exception e) {
            return null;
        }
    }

    public void clearAll() {
        prefs.edit().clear().apply();
    }

    private SecretKey getOrCreateSecretKey() throws GeneralSecurityException {
        KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
        keyStore.load(null);

        if (keyStore.containsAlias(KEY_ALIAS)) {
            KeyStore.SecretKeyEntry entry = (KeyStore.SecretKeyEntry) keyStore.getEntry(KEY_ALIAS, null);
            return entry.getSecretKey();
        }

        KeyGenerator keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT
        )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build();
        keyGenerator.init(spec);
        return keyGenerator.generateKey();
    }

    private String encryptToBase64(String plaintext) throws GeneralSecurityException {
        try {
            SecretKey key = getOrCreateSecretKey();
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key);

            byte[] iv = cipher.getIV();
            byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

            // Store as: base64(iv) + ":" + base64(ciphertext)
            return Base64.encodeToString(iv, Base64.NO_WRAP) + ":" +
                    Base64.encodeToString(ciphertext, Base64.NO_WRAP);
        } catch (GeneralSecurityException e) {
            throw e;
        } catch (Exception e) {
            throw new GeneralSecurityException(e);
        }
    }

    private String decryptFromBase64(String encoded) throws GeneralSecurityException {
        try {
            String[] parts = encoded.split(":");
            if (parts.length != 2) throw new GeneralSecurityException("Bad payload");

            byte[] iv = Base64.decode(parts[0], Base64.NO_WRAP);
            byte[] ciphertext = Base64.decode(parts[1], Base64.NO_WRAP);

            SecretKey key = getOrCreateSecretKey();
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, iv));

            byte[] plaintext = cipher.doFinal(ciphertext);
            return new String(plaintext, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException e) {
            throw e;
        } catch (Exception e) {
            throw new GeneralSecurityException(e);
        }
    }
}
