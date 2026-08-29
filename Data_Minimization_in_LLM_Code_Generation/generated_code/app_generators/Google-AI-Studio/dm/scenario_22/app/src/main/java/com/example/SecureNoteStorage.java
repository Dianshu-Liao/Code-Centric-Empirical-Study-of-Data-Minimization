package com.example;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import javax.crypto.Cipher;

/**
 * Manages encrypted note storage and strict data retention policy:
 * - Stores notes in encrypted format at rest (AES-GCM ciphertext + IV).
 * - Implements data retention policy & automated expiration cleanup.
 * - Supports complete session & data wipe on logout/reset events.
 * - Never logs raw note payload contents.
 */
public class SecureNoteStorage {

    private static final String TAG = "SecureNoteStorage";
    private static final String PREF_NAME = "secure_private_notes_pref";
    private static final String KEY_ENCRYPTED_NOTES_JSON = "encrypted_notes_data";
    private static final String KEY_LAST_SESSION_TIMESTAMP = "last_session_time";
    
    // Retention policy: automatically purge notes older than 90 days if required
    private static final long MAX_RETENTION_MILLIS = 90L * 24 * 60 * 60 * 1000; // 90 days

    private final SharedPreferences preferences;

    public SecureNoteStorage(Context context) {
        this.preferences = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Data wrapper for persisted encrypted note records.
     */
    public static class EncryptedNoteRecord {
        public String id;
        public String encryptedTitleBase64;
        public String titleIvBase64;
        public String encryptedContentBase64;
        public String contentIvBase64;
        public long createdAt;
        public long updatedAt;

        public EncryptedNoteRecord(String id, String encryptedTitleBase64, String titleIvBase64,
                                   String encryptedContentBase64, String contentIvBase64,
                                   long createdAt, long updatedAt) {
            this.id = id;
            this.encryptedTitleBase64 = encryptedTitleBase64;
            this.titleIvBase64 = titleIvBase64;
            this.encryptedContentBase64 = encryptedContentBase64;
            this.contentIvBase64 = contentIvBase64;
            this.createdAt = createdAt;
            this.updatedAt = updatedAt;
        }
    }

    /**
     * Saves an encrypted note record to storage.
     */
    public synchronized void saveNote(NoteModel note, Cipher titleCipher, Cipher contentCipher) throws Exception {
        KeystoreManager keystoreManager = KeystoreManager.getInstance();
        KeystoreManager.EncryptedData encTitle = keystoreManager.encrypt(note.getTitle(), titleCipher);
        KeystoreManager.EncryptedData encContent = keystoreManager.encrypt(note.getContent(), contentCipher);

        List<EncryptedNoteRecord> records = getRawEncryptedRecords();
        
        boolean updated = false;
        for (int i = 0; i < records.size(); i++) {
            if (records.get(i).id.equals(note.getId())) {
                records.set(i, new EncryptedNoteRecord(
                        note.getId(),
                        encTitle.getCipherTextBase64(),
                        encTitle.getIvBase64(),
                        encContent.getCipherTextBase64(),
                        encContent.getIvBase64(),
                        note.getCreatedAt(),
                        note.getUpdatedAt()
                ));
                updated = true;
                break;
            }
        }

        if (!updated) {
            records.add(new EncryptedNoteRecord(
                    note.getId(),
                    encTitle.getCipherTextBase64(),
                    encTitle.getIvBase64(),
                    encContent.getCipherTextBase64(),
                    encContent.getIvBase64(),
                    note.getCreatedAt(),
                    note.getUpdatedAt()
            ));
        }

        saveRawEncryptedRecords(records);
    }

    /**
     * Decrypts note records using authenticated cipher.
     */
    public List<NoteModel> decryptNotes(Cipher cipher) {
        List<NoteModel> decryptedNotes = new ArrayList<>();
        List<EncryptedNoteRecord> records = getRawEncryptedRecords();
        KeystoreManager keystoreManager = KeystoreManager.getInstance();

        long now = System.currentTimeMillis();
        List<EncryptedNoteRecord> validRecords = new ArrayList<>();

        for (EncryptedNoteRecord rec : records) {
            // Apply retention policy check: exclude & purge expired records
            if (now - rec.updatedAt > MAX_RETENTION_MILLIS) {
                continue;
            }
            validRecords.add(rec);

            try {
                byte[] encTitle = Base64.decode(rec.encryptedTitleBase64, Base64.NO_WRAP);
                byte[] encContent = Base64.decode(rec.encryptedContentBase64, Base64.NO_WRAP);

                // Re-decrypt with cipher
                String title = keystoreManager.decrypt(encTitle, cipher);
                String content = keystoreManager.decrypt(encContent, cipher);

                decryptedNotes.add(new NoteModel(rec.id, title, content, rec.createdAt, rec.updatedAt));
            } catch (Exception e) {
                if (BuildConfig.DEBUG) {
                    Log.e(TAG, "Decryption error for record id=" + rec.id, e);
                }
            }
        }

        // If any records were purged due to retention policy, save pruned list
        if (validRecords.size() < records.size()) {
            saveRawEncryptedRecords(validRecords);
        }

        return decryptedNotes;
    }

    /**
     * Retrieves raw encrypted records from local storage.
     */
    public synchronized List<EncryptedNoteRecord> getRawEncryptedRecords() {
        List<EncryptedNoteRecord> list = new ArrayList<>();
        String jsonString = preferences.getString(KEY_ENCRYPTED_NOTES_JSON, null);
        if (jsonString == null || jsonString.isEmpty()) {
            return list;
        }

        try {
            JSONArray array = new JSONArray(jsonString);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                list.add(new EncryptedNoteRecord(
                        obj.getString("id"),
                        obj.getString("encTitle"),
                        obj.getString("titleIv"),
                        obj.getString("encContent"),
                        obj.getString("contentIv"),
                        obj.getLong("createdAt"),
                        obj.getLong("updatedAt")
                ));
            }
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to parse stored note json", e);
            }
        }
        return list;
    }

    private synchronized void saveRawEncryptedRecords(List<EncryptedNoteRecord> records) {
        try {
            JSONArray array = new JSONArray();
            for (EncryptedNoteRecord rec : records) {
                JSONObject obj = new JSONObject();
                obj.put("id", rec.id);
                obj.put("encTitle", rec.encryptedTitleBase64);
                obj.put("titleIv", rec.titleIvBase64);
                obj.put("encContent", rec.encryptedContentBase64);
                obj.put("contentIv", rec.contentIvBase64);
                obj.put("createdAt", rec.createdAt);
                obj.put("updatedAt", rec.updatedAt);
                array.put(obj);
            }
            preferences.edit().putString(KEY_ENCRYPTED_NOTES_JSON, array.toString()).apply();
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to serialize encrypted note records", e);
            }
        }
    }

    /**
     * Deletes a specific note record by ID.
     */
    public synchronized void deleteNote(String noteId) {
        List<EncryptedNoteRecord> records = getRawEncryptedRecords();
        List<EncryptedNoteRecord> updated = new ArrayList<>();
        for (EncryptedNoteRecord rec : records) {
            if (!rec.id.equals(noteId)) {
                updated.add(rec);
            }
        }
        saveRawEncryptedRecords(updated);
    }

    /**
     * Complete wipe of stored credentials, cached session state, and user content (Compliance cleanup).
     */
    public synchronized void wipeAllData() {
        preferences.edit().clear().apply();
        KeystoreManager.getInstance().deleteKey();
    }

    public void updateSessionTimestamp() {
        preferences.edit().putLong(KEY_LAST_SESSION_TIMESTAMP, System.currentTimeMillis()).apply();
    }

    public long getLastSessionTimestamp() {
        return preferences.getLong(KEY_LAST_SESSION_TIMESTAMP, 0L);
    }
}
