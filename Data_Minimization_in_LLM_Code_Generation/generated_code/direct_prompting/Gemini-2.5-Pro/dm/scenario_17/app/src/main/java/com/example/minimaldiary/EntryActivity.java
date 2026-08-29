package com.example.minimaldiary;

import android.os.Bundle;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.LiveData;

import com.example.minimaldiary.database.AppDatabase;
import com.example.minimaldiary.database.DiaryEntry;
import com.example.minimaldiary.databinding.ActivityEntryBinding;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class EntryActivity extends AppCompatActivity {

    public static final String EXTRA_ENTRY_ID = "com.example.minimaldiary.EXTRA_ENTRY_ID";
    private static final int DEFAULT_ENTRY_ID = -1;

    private ActivityEntryBinding binding;
    private AppDatabase db;
    private int entryId = DEFAULT_ENTRY_ID;
    private LiveData<DiaryEntry> entryLiveData;
    private DiaryEntry currentEntry;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityEntryBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbarEntry);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        db = AppDatabase.getDatabase(getApplicationContext());

        entryId = getIntent().getIntExtra(EXTRA_ENTRY_ID, DEFAULT_ENTRY_ID);

        if (entryId == DEFAULT_ENTRY_ID) {
            // New entry
            setTitle("New Entry");
            currentEntry = new DiaryEntry(new Date(), "", null);
            populateUI(currentEntry);
        } else {
            // Existing entry
            setTitle("Edit Entry");
            entryLiveData = db.diaryEntryDao().getEntryById(entryId);
            entryLiveData.observe(this, entry -> {
                if (entry != null) {
                    currentEntry = entry;
                    populateUI(currentEntry);
                    // Stop observing after initial load to prevent overwriting user edits
                    entryLiveData.removeObservers(this);
                }
            });
        }
    }

    private void populateUI(DiaryEntry entry) {
        if (entry == null) return;

        SimpleDateFormat dateFormat = new SimpleDateFormat("MMMM d, yyyy", Locale.getDefault());
        binding.textViewEntryDate.setText(dateFormat.format(entry.date));
        binding.editTextContent.setText(entry.content);

        // Set selected mood chip
        if (entry.mood != null) {
            for (int i = 0; i < binding.chipGroupMood.getChildCount(); i++) {
                Chip chip = (Chip) binding.chipGroupMood.getChildAt(i);
                if (chip.getText().toString().equalsIgnoreCase(entry.mood)) {
                    chip.setChecked(true);
                    break;
                }
            }
        }
    }

    private void saveEntry() {
        String content = binding.editTextContent.getText().toString().trim();
        if (content.isEmpty()) {
            Toast.makeText(this, "Entry cannot be empty", Toast.LENGTH_SHORT).show();
            return;
        }

        String mood = null;
        int checkedChipId = binding.chipGroupMood.getCheckedChipId();
        if (checkedChipId != View.NO_ID) {
            Chip selectedChip = findViewById(checkedChipId);
            mood = selectedChip.getText().toString();
        }

        currentEntry.setContent(content);
        currentEntry.setMood(mood);
        // Date is set on creation and not changed

        AppDatabase.databaseWriteExecutor.execute(() -> {
            if (entryId == DEFAULT_ENTRY_ID) {
                db.diaryEntryDao().insert(currentEntry);
            } else {
                db.diaryEntryDao().update(currentEntry);
            }
            runOnUiThread(() -> {
                Toast.makeText(this, R.string.entry_saved, Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }

    private void deleteEntry() {
        if (entryId != DEFAULT_ENTRY_ID && currentEntry != null) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.action_delete)
                    .setMessage(R.string.delete_confirmation)
                    .setPositiveButton(R.string.delete_confirm, (dialog, which) -> {
                        AppDatabase.databaseWriteExecutor.execute(() -> {
                            db.diaryEntryDao().delete(currentEntry);
                            runOnUiThread(() -> {
                                Toast.makeText(this, R.string.entry_deleted, Toast.LENGTH_SHORT).show();
                                finish();
                            });
                        });
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.menu_entry, menu);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        // Hide delete button for new entries
        MenuItem deleteItem = menu.findItem(R.id.action_delete);
        if (deleteItem != null) {
            deleteItem.setVisible(entryId != DEFAULT_ENTRY_ID);
        }
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_save) {
            saveEntry();
            return true;
        } else if (id == R.id.action_delete) {
            deleteEntry();
            return true;
        } else if (id == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
