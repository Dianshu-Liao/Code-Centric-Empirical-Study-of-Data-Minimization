package com.example.bookmarks.security;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

public class TokenStore {
    private static final String PREFS = "secure_token_store";
    private static final String K_IV = "token_iv";
    private static final String K_CIPHER = "token_cipher";
    private static final String K_EXP = "token_exp";

    private final SharedPreferences prefs;
    private final CryptoManager cryptoManager;

    public TokenStore(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        this.cryptoManager = new CryptoManager();
    }

    public void putShortLivedToken(String token, long expiryEpochMs) throws Exception {
        CryptoManager.EncryptedPayload payload = cryptoManager.encrypt(token);
        prefs.edit()
                .putString(K_IV, payload.ivBase64)
                .putString(K_CIPHER, payload.cipherTextBase64)
                .putLong(K_EXP, expiryEpochMs)
                .apply();
    }

    public String getValidTokenOrNull() {
        long expiry = prefs.getLong(K_EXP, 0L);
        if (expiry <= System.currentTimeMillis()) {
            clear();
            return null;
        }
        String iv = prefs.getString(K_IV, null);
        String cipherText = prefs.getString(K_CIPHER, null);
        if (TextUtils.isEmpty(iv) || TextUtils.isEmpty(cipherText)) {
            clear();
            return null;
        }
        try {
            return cryptoManager.decrypt(iv, cipherText);
        } catch (Exception ex) {
            clear();
            return null;
        }
    }

    public void clear() {
        prefs.edit().clear().apply();
    }
}
