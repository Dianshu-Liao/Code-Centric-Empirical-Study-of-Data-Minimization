package com.diary.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.SearchView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.diary.app.data.DiaryDatabaseHelper;
import com.diary.app.data.DiaryEntry;
import com.diary.app.ui.DiaryAdapter;
import com.diary.app.util.BiometricAuthHelper;
import com.diary.app.util.DataRetentionManager;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

/**
 * Main screen: lists all diary entries with search and FAB for adding new entries.
 *
 * Biometric app-lock is checked onResume (not on launch via a lifecycle callback)
 * and only when the user has explicitly enabled it in Settings.
 */
public class MainActivity extends AppCompatActivity implements DiaryAdapter.OnEntryClickListener {

    private static final int REQUEST_ADD_ENTRY = 1;
    private static final int REQUEST_EDIT_ENTRY = 2;

    private DiaryDatabaseHelper dbHelper;
    private DataRetentionManager retentionManager;
    private BiometricAuthHelper biometricAuthHelper;
    private DiaryAdapter adapter;
    private RecyclerView recyclerView;
    private View emptyView;
    private SearchView searchView;
    private boolean biometricPassed = false;

    private final ActivityResultLauncher<Intent> addEntryLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == RESULT_OK) {
                            loadEntries(null);
                        }
                    });

    private final ActivityResultLauncher<Intent> editEntryLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == RESULT_OK) {
                            loadEntries(null);
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = new DiaryDatabaseHelper(this);
        retentionManager = new DataRetentionManager(this, dbHelper);
        biometricAuthHelper = new BiometricAuthHelper(this);

        setupViews();
        retentionManager.performScheduledCleanup();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!biometricPassed && biometricAuthHelper.isBiometricEnabled()) {
            biometricAuthHelper.authenticate(this,
                    () -> {
                        biometricPassed = true;
                        loadEntries(null);
                    },
                    () -> finishAffinity(),
                    () -> finishAffinity()
            );
        } else {
            loadEntries(null);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        biometricAuthHelper.cancel();
    }

    private void setupViews() {
        recyclerView = findViewById(R.id.recycler_entries);
        emptyView = findViewById(R.id.empty_view);
        searchView = findViewById(R.id.search_view);
        FloatingActionButton fab = findViewById(R.id.fab_add_entry);
        View settingsButton = findViewById(R.id.btn_settings);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new DiaryAdapter(this);
        recyclerView.setAdapter(adapter);

        fab.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddEditEntryActivity.class);
            addEntryLauncher.launch(intent);
        });

        settingsButton.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, SettingsActivity.class);
            startActivity(intent);
        });

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                loadEntries(query.trim());
                searchView.clearFocus();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                loadEntries(newText.trim());
                return true;
            }
        });

        searchView.setOnCloseListener(() -> {
            loadEntries(null);
            return false;
        });
    }

    private void loadEntries(@Nullable String query) {
        List<DiaryEntry> entries;
        if (query != null && !query.isEmpty()) {
            entries = dbHelper.searchByTitle(query);
        } else {
            entries = dbHelper.getAllEntriesPreview();
        }

        adapter.submitList(entries);

        if (entries.isEmpty()) {
            recyclerView.setVisibility(View.GONE);
            emptyView.setVisibility(View.VISIBLE);
        } else {
            recyclerView.setVisibility(View.VISIBLE);
            emptyView.setVisibility(View.GONE);
        }
    }

    @Override
    public void onEntryClick(DiaryEntry entry) {
        Intent intent = new Intent(this, EntryDetailActivity.class);
        intent.putExtra(EntryDetailActivity.EXTRA_ENTRY_ID, entry.getId());
        editEntryLauncher.launch(intent);
    }
}
