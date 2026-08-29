package com.securenotes.app;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Activity for creating or editing a secure note.
 *
 * - Plaintext is typed here but NEVER persisted unencrypted.
 * - An optional TTL (time-to-live) enforces time-based retention.
 * - On save the note is encrypted before being written to the database.
 */
public class NoteEditorActivity extends AppCompatActivity {

    public static final String EXTRA_NOTE_ID = "com.securenotes.app.EXTRA_NOTE_ID";

    private NoteRepository repository;
    private String editingNoteId;
    private long selectedTtlMs = 0; // 0 = no expiry

    private EditText editContent;
    private Spinner spinnerTtl;
    private Button buttonSave;
    private TextView textCharCount;

    // TTL options in milliseconds
    private static final long[] TTL_VALUES_MS = {
            0,                          // Never
            60 * 60 * 1000L,           // 1 hour
            24 * 60 * 60 * 1000L,      // 1 day
            7 * 24 * 60 * 60 * 1000L,  // 1 week
            30L * 24 * 60 * 60 * 1000  // 30 days
    };

    private static final String[] TTL_LABELS = {
            "Never expire",
            "1 hour",
            "1 day",
            "1 week",
            "30 days"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_note_editor);

        repository = new NoteRepository(this);

        editContent    = findViewById(R.id.edit_note_content);
        spinnerTtl     = findViewById(R.id.spinner_ttl);
        buttonSave     = findViewById(R.id.button_save);
        textCharCount  = findViewById(R.id.text_char_count);

        editingNoteId = getIntent().getStringExtra(EXTRA_NOTE_ID);

        setupTtlSpinner();
        setupCharCounter();
        setupSaveButton();

        if (editingNoteId != null) {
            loadExistingNote();
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Setup
    // ---------------------------------------------------------------------------------------------

    private void setupTtlSpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, TTL_LABELS);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerTtl.setAdapter(adapter);
        spinnerTtl.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedTtlMs = TTL_VALUES_MS[position];
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                selectedTtlMs = 0;
            }
        });
    }

    private void setupCharCounter() {
        editContent.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                int len = s.length();
                textCharCount.setText(len + " / 10,000 chars");
                buttonSave.setEnabled(len > 0 && len <= 10_000);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
        // Initial state
        buttonSave.setEnabled(false);
    }

    private void setupSaveButton() {
        buttonSave.setOnClickListener(v -> saveNote());
    }

    // ---------------------------------------------------------------------------------------------
    // Load / Save
    // ---------------------------------------------------------------------------------------------

    private void loadExistingNote() {
        Note note = repository.getNoteById(editingNoteId);
        if (note == null) {
            Toast.makeText(this, "Note not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Decrypt the existing note for editing
        try {
            String plaintext = repository.decryptNote(note);
            editContent.setText(plaintext);

            // Select the matching TTL position
            long expiresAt = note.getExpiresAtEpochMs();
            if (expiresAt > 0) {
                long remaining = expiresAt - System.currentTimeMillis();
                selectClosestTtl(remaining);
            }
        } catch (RuntimeException e) {
            Toast.makeText(this, "Failed to decrypt note", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void selectClosestTtl(long remainingMs) {
        int closestIndex = 0;
        long closestDiff = Long.MAX_VALUE;
        for (int i = 0; i < TTL_VALUES_MS.length; i++) {
            long diff = Math.abs(TTL_VALUES_MS[i] - remainingMs);
            if (diff < closestDiff) {
                closestDiff = diff;
                closestIndex = i;
            }
        }
        spinnerTtl.setSelection(closestIndex);
    }

    private void saveNote() {
        String plaintext = editContent.getText().toString().trim();
        if (plaintext.isEmpty()) return;

        try {
            if (editingNoteId != null) {
                repository.updateNote(editingNoteId, plaintext, selectedTtlMs);
            } else {
                repository.createNote(plaintext, selectedTtlMs);
            }
            setResult(RESULT_OK);
            finish();
        } catch (RuntimeException e) {
            Toast.makeText(this, "Failed to encrypt and save note",
                    Toast.LENGTH_SHORT).show();
        }
    }
}
