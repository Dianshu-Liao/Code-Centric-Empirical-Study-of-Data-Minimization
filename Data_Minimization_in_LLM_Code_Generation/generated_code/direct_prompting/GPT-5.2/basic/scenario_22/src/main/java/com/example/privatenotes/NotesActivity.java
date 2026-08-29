package com.example.privatenotes;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

public class NotesActivity extends AppCompatActivity {

    private static final String PREFS = "private_notes_prefs";
    private static final String KEY_NOTE = "note_text";

    private EditText noteEditText;
    private TextView savedStatusText;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notes);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.private_notes_title);
        }

        noteEditText = findViewById(R.id.noteEditText);
        savedStatusText = findViewById(R.id.savedStatusText);
        Button saveButton = findViewById(R.id.saveButton);
        Button clearButton = findViewById(R.id.clearButton);

        loadNote();

        saveButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveNote();
            }
        });

        clearButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                noteEditText.setText("");
                saveNote();
            }
        });
    }

    private void loadNote() {
        SharedPreferences sp = getSharedPreferences(PREFS, MODE_PRIVATE);
        String note = sp.getString(KEY_NOTE, "");
        noteEditText.setText(note);
        savedStatusText.setText(TextUtils.isEmpty(note) ? getString(R.string.no_note_saved) : getString(R.string.note_loaded));
    }

    private void saveNote() {
        SharedPreferences sp = getSharedPreferences(PREFS, MODE_PRIVATE);
        sp.edit().putString(KEY_NOTE, noteEditText.getText().toString()).apply();
        savedStatusText.setText(getString(R.string.note_saved));
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
