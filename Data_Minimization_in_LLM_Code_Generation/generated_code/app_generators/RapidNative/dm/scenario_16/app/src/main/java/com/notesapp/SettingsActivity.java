package com.notesapp;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.preference.PreferenceManager;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.notesapp.data.NoteDao;
import com.notesapp.data.NotesDatabaseHelper;
import com.notesapp.security.CryptoManager;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Settings screen with data management options.
 * Permissions are not requested here — only user-initiated data operations.
 */
public class SettingsActivity extends AppCompatActivity {

    private static final String PREF_SORT_ORDER = "sort_order";
    private static final String SORT_NEWEST = "newest";
    private static final String SORT_OLDEST = "oldest";

    private MaterialButton btnSortOrder;
    private TextView textEncryptionStatus;
    private TextView textNoteCount;
    private MaterialButton btnDeleteAll;

    private NoteDao noteDao;
    private SharedPreferences prefs;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        MaterialToolbar toolbar = findViewById(R.id.toolbar_settings);
        toolbar.setNavigationOnClickListener(v -> finish());

        btnSortOrder = findViewById(R.id.btn_sort_order);
        textEncryptionStatus = findViewById(R.id.text_encryption_status);
        textNoteCount = findViewById(R.id.text_note_count);
        btnDeleteAll = findViewById(R.id.btn_delete_all);

        prefs = PreferenceManager.getDefaultSharedPreferences(this);

        String currentSort = prefs.getString(PREF_SORT_ORDER, SORT_NEWEST);
        updateSortButtonText(currentSort);

        btnSortOrder.setOnClickListener(v -> toggleSortOrder());
        btnDeleteAll.setOnClickListener(v -> confirmDeleteAll());

        executor.execute(() -> {
            try {
                CryptoManager.getInstance().initKey();
                textEncryptionStatus.post(() ->
                    textEncryptionStatus.setText(R.string.encryption_enabled));
            } catch (GeneralSecurityException | IOException e) {
                textEncryptionStatus.post(() ->
                    textEncryptionStatus.setText("Unavailable"));
            }

            NotesDatabaseHelper dbHelper = NotesDatabaseHelper.getInstance(this);
            noteDao = new NoteDao(dbHelper.getReadableDatabase(), CryptoManager.getInstance());

            int count = noteDao.getCount();
            mainHandler.post(() -> textNoteCount.setText(String.valueOf(count)));
        });
    }

    private void toggleSortOrder() {
        String current = prefs.getString(PREF_SORT_ORDER, SORT_NEWEST);
        String next = SORT_NEWEST.equals(current) ? SORT_OLDEST : SORT_NEWEST;
        prefs.edit().putString(PREF_SORT_ORDER, next).apply();
        updateSortButtonText(next);
    }

    private void updateSortButtonText(String sortOrder) {
        int resId = SORT_NEWEST.equals(sortOrder)
            ? R.string.sort_newest_first
            : R.string.sort_oldest_first;
        btnSortOrder.setText(resId);
    }

    private void confirmDeleteAll() {
        new MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_all_confirm_title)
            .setMessage(R.string.delete_all_confirm_message)
            .setPositiveButton(R.string.delete, (dialog, which) -> {
                executor.execute(() -> {
                    noteDao.deleteAll();
                    mainHandler.post(() -> {
                        textNoteCount.setText("0");
                        setResult(RESULT_OK);
                    });
                });
            })
            .setNegativeButton(R.string.cancel, null)
            .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
