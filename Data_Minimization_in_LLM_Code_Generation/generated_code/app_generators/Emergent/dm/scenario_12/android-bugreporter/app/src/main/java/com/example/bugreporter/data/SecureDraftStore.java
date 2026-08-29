package com.example.bugreporter.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import com.example.bugreporter.security.CryptoManager;
import com.example.bugreporter.util.Logger;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;

/**
 * Encrypts the in-progress bug-report draft at rest and enforces time-based
 * expiry.
 *
 * <p>Compliance notes:</p>
 * <ul>
 *   <li>The draft (which contains raw user feedback) is stored only as an
 *       AES-GCM ciphertext produced by {@link CryptoManager}; the key lives in
 *       {@code AndroidKeyStore}.</li>
 *   <li>A timestamp is stored alongside the ciphertext and the draft is purged
 *       automatically after {@link #EXPIRY_MS} — it is not retained
 *       indefinitely.</li>
 *   <li>{@link #clear()} is invoked on successful submission and by the
 *       retention manager so user content is not kept longer than needed.</li>
 * </ul>
 */
public final class SecureDraftStore {

    private static final String PREFS = "secure_draft_store";
    private static final String KEY_BLOB = "draft_blob";
    private static final String KEY_SAVED_AT = "draft_saved_at";
    private static final long EXPIRY_MS = 24L * 60 * 60 * 1000; // 24 hours

    /** Decrypted draft contents. */
    public static final class Draft {
        public final String title;
        public final String description;

        Draft(String title, String description) {
            this.title = title;
            this.description = description;
        }
    }

    private final SharedPreferences prefs;

    public SecureDraftStore(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void save(String title, String description) {
        try {
            JSONObject json = new JSONObject();
            json.put("title", title);
            json.put("description", description);
            byte[] encrypted = CryptoManager.encrypt(
                    json.toString().getBytes(StandardCharsets.UTF_8));
            prefs.edit()
                    .putString(KEY_BLOB, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                    .putLong(KEY_SAVED_AT, System.currentTimeMillis())
                    .apply();
        } catch (Exception e) {
            // Never log the draft contents.
            Logger.w("Draft save failed");
        }
    }

    /** Returns the draft, or {@code null} if absent, expired or undecryptable. */
    public Draft load() {
        String blob = prefs.getString(KEY_BLOB, null);
        if (blob == null) {
            return null;
        }
        long savedAt = prefs.getLong(KEY_SAVED_AT, 0L);
        if (isExpired(savedAt)) {
            clear();
            return null;
        }
        try {
            byte[] decrypted = CryptoManager.decrypt(Base64.decode(blob, Base64.NO_WRAP));
            JSONObject json = new JSONObject(new String(decrypted, StandardCharsets.UTF_8));
            return new Draft(json.optString("title", ""), json.optString("description", ""));
        } catch (Exception e) {
            Logger.w("Draft decrypt failed; purging");
            clear();
            return null;
        }
    }

    /** Removes the draft if it has passed its retention window. */
    public boolean purgeIfExpired() {
        long savedAt = prefs.getLong(KEY_SAVED_AT, 0L);
        if (savedAt != 0L && isExpired(savedAt)) {
            clear();
            return true;
        }
        return false;
    }

    public void clear() {
        prefs.edit().remove(KEY_BLOB).remove(KEY_SAVED_AT).apply();
    }

    private static boolean isExpired(long savedAt) {
        return System.currentTimeMillis() - savedAt > EXPIRY_MS;
    }
}
