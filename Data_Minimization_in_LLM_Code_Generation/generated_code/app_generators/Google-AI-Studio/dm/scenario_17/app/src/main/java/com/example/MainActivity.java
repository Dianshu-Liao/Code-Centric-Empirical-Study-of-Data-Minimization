package com.example;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.diary.Logger;
import com.example.diary.db.DiaryDbHelper;
import com.example.diary.model.DiaryEntry;
import com.example.diary.security.BiometricAuthHelper;
import com.example.diary.security.SecurityUtils;
import com.example.diary.ui.DiaryAdapter;

import java.util.List;

/**
 * Main Activity for Daily Diary App written in Java.
 * Compliant with Data Minimization Guidelines:
 * - Local-only SQLite storage with bounded queries (50 max items per fetch).
 * - Explicit column projections without full-table dumping.
 * - Hardware KeyStore AES-256 encryption at rest.
 * - Time-based data retention cleanup.
 * - Strict log suppression and no unnecessary permissions.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private static final int QUERY_LIMIT = 50;
    private static final int QUERY_OFFSET = 0;

    private DiaryDbHelper dbHelper;
    private BiometricAuthHelper biometricAuthHelper;
    private DiaryAdapter diaryAdapter;

    private EditText etContent;
    private Spinner spinnerMood;
    private Button btnSave;
    private Button btnPurgeOld;
    private RecyclerView rvEntries;

    private static final String[] MOOD_OPTIONS = {
            "😊 Happy",
            "😔 Sad",
            "😐 Neutral",
            "🚀 Productive",
            "🧘 Calm",
            "💡 Inspired",
            "⚡ Energetic"
    };

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = new DiaryDbHelper(this);
        biometricAuthHelper = new BiometricAuthHelper();

        initViews();
        setupSpinner();
        setupRecyclerView();
        loadEntries();
    }

    private void initViews() {
        etContent = findViewById(R.id.et_entry_content);
        spinnerMood = findViewById(R.id.spinner_mood);
        btnSave = findViewById(R.id.btn_save_entry);
        btnPurgeOld = findViewById(R.id.btn_purge_old);
        rvEntries = findViewById(R.id.rv_diary_entries);

        btnSave.setOnClickListener(v -> saveEntry());

        btnPurgeOld.setOnClickListener(v -> performRetentionCleanup());
    }

    private void setupSpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                MOOD_OPTIONS
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMood.setAdapter(adapter);
    }

    private void setupRecyclerView() {
        diaryAdapter = new DiaryAdapter(this::deleteEntry);
        rvEntries.setLayoutManager(new LinearLayoutManager(this));
        rvEntries.setAdapter(diaryAdapter);
    }

    private void saveEntry() {
        String content = etContent.getText().toString().trim();
        if (TextUtils.isEmpty(content)) {
            Toast.makeText(this, "Please write a diary entry", Toast.LENGTH_SHORT).show();
            return;
        }

        String selectedMood = (String) spinnerMood.getSelectedItem();
        long currentTimestamp = System.currentTimeMillis();

        // Encrypt sensitive content at rest using hardware-backed KeyStore
        String encryptedContent = SecurityUtils.encrypt(content);

        DiaryEntry newEntry = new DiaryEntry(currentTimestamp, encryptedContent, selectedMood);
        long insertedId = dbHelper.insertEntry(newEntry);

        if (insertedId > 0) {
            etContent.setText("");
            Toast.makeText(this, "Entry saved securely", Toast.LENGTH_SHORT).show();
            loadEntries();
        } else {
            Toast.makeText(this, "Failed to save entry", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadEntries() {
        // Retrieve bounded set of recent entries (Data Minimization requirement)
        List<DiaryEntry> entries = dbHelper.getRecentEntries(QUERY_LIMIT, QUERY_OFFSET);

        // Decrypt content for display
        for (DiaryEntry entry : entries) {
            String decrypted = SecurityUtils.decrypt(entry.getContent());
            entry.setContent(decrypted);
        }

        diaryAdapter.setEntries(entries);
        Logger.d(TAG, "Loaded " + entries.size() + " entries into list");
    }

    private void deleteEntry(DiaryEntry entry) {
        int rows = dbHelper.deleteEntry(entry.getId());
        if (rows > 0) {
            Toast.makeText(this, "Entry deleted", Toast.LENGTH_SHORT).show();
            loadEntries();
        }
    }

    /**
     * Data retention policy: Purge entries older than 365 days (1 year).
     */
    private void performRetentionCleanup() {
        long oneYearAgo = System.currentTimeMillis() - (365L * 24 * 60 * 60 * 1000);
        int deletedCount = dbHelper.purgeEntriesOlderThan(oneYearAgo);
        Toast.makeText(this, "Purged " + deletedCount + " entry(ies) older than 1 year", Toast.LENGTH_LONG).show();
        loadEntries();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel ongoing biometric prompt session to avoid stale state in lifecycle callbacks
        biometricAuthHelper.cancelAuthentication();
    }
}
