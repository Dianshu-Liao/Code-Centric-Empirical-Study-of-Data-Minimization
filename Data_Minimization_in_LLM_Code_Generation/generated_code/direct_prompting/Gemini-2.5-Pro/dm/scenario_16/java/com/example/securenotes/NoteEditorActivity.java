package com.example.securenotes;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.securenotes.data.Note;
import com.example.securenotes.data.NotesDataSource;

public class NoteEditorActivity extends AppCompatActivity {

    public static final String EXTRA_NOTE_ID = "com.example.securenotes.NOTE_ID";
    private static final long INVALID_NOTE_ID = -1;

    private EditText titleEditText;
    private EditText contentEditText;
    private NotesDataSource dataSource;
    private long noteId = INVALID_NOTE_ID;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_note_editor);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        titleEditText = findViewById(R.id.edit_text_title);
        contentEditText = findViewById(R.id.edit_text_content);
        dataSource = new NotesDataSource(this);

        noteId = getIntent().getLongExtra(EXTRA_NOTE_ID, INVALID_NOTE_ID);

        if (noteId != INVALID_NOTE_ID) {
            setTitle("Edit Note");
            // Data minimization: Load full note content only when editing a specific note.
            Note note = dataSource.getNote(noteId);
            if (note != null) {
                titleEditText.setText(note.getTitle());
                contentEditText.setText(note.getContent());
            }
        } else {
            setTitle("New Note");
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_editor, menu);
        // Hide delete button for new notes
        if (noteId == INVALID_NOTE_ID) {
            MenuItem deleteItem = menu.findItem(R.id.action_delete);
            if (deleteItem != null) {
                deleteItem.setVisible(false);
            }
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_save) {
            saveNote();
            return true;
        } else if (id == R.id.action_delete) {
            confirmDelete();
            return true;
        } else if (id == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void saveNote() {
        String title = titleEditText.getText().toString().trim();
        String content = contentEditText.getText().toString().trim();

        if (TextUtils.isEmpty(title)) {
            Toast.makeText(this, R.string.empty_title_error, Toast.LENGTH_SHORT).show();
            return;
        }

        if (noteId == INVALID_NOTE_ID) {
            dataSource.createNote(title, content);
        } else {
            Note note = new Note(noteId, title, content);
            dataSource.updateNote(note);
        }

        Toast.makeText(this, R.string.note_saved, Toast.LENGTH_SHORT).show();
        finish();
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.confirm_delete)
                .setMessage("Are you sure you want to delete this note?")
                .setPositiveButton(R.string.delete, (dialog, which) -> deleteNote())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void deleteNote() {
        if (noteId != INVALID_NOTE_ID) {
            dataSource.deleteNote(noteId);
            Toast.makeText(this, R.string.note_deleted, Toast.LENGTH_SHORT).show();
            finish();
        }
    }
}
