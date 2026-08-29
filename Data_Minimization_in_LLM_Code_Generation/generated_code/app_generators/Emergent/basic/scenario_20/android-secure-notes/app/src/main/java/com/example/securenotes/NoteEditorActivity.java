package com.example.securenotes;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.securenotes.data.Note;
import com.example.securenotes.data.NotesRepository;

/**
 * Create / view / edit a single note. Content is decrypted only in memory when
 * opening an existing note and re-encrypted the moment it is saved.
 */
public final class NoteEditorActivity extends AppCompatActivity {

    public static final String EXTRA_NOTE_ID = "extra_note_id";
    private static final long NO_ID = -1L;

    private NotesRepository repository;
    private EditText titleInput;
    private EditText contentInput;
    private long noteId = NO_ID;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_note_editor);

        Toolbar toolbar = findViewById(R.id.editor_toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        repository = new NotesRepository(this);
        titleInput = findViewById(R.id.input_title);
        contentInput = findViewById(R.id.input_content);

        noteId = getIntent().getLongExtra(EXTRA_NOTE_ID, NO_ID);
        if (noteId != NO_ID) {
            loadNote(noteId);
        }
    }

    private void loadNote(long id) {
        try {
            Note note = repository.getById(id);
            if (note != null) {
                titleInput.setText(note.getTitle());
                contentInput.setText(note.getContent());
            }
        } catch (Exception e) {
            Toast.makeText(this, R.string.error_decrypt, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_editor, menu);
        menu.findItem(R.id.action_delete).setVisible(noteId != NO_ID);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_save) {
            saveNote();
            return true;
        } else if (id == R.id.action_delete) {
            deleteNote();
            return true;
        } else if (id == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void saveNote() {
        String title = titleInput.getText().toString().trim();
        String content = contentInput.getText().toString();

        if (TextUtils.isEmpty(title)) {
            title = getString(R.string.untitled_note);
        }
        if (TextUtils.isEmpty(content.trim())) {
            Toast.makeText(this, R.string.error_empty_note, Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            if (noteId == NO_ID) {
                repository.insert(title, content);
            } else {
                repository.update(noteId, title, content);
            }
            Toast.makeText(this, R.string.note_saved, Toast.LENGTH_SHORT).show();
            finish();
        } catch (Exception e) {
            Toast.makeText(this, R.string.error_encrypt, Toast.LENGTH_LONG).show();
        }
    }

    private void deleteNote() {
        if (noteId != NO_ID) {
            repository.delete(noteId);
            Toast.makeText(this, R.string.note_deleted, Toast.LENGTH_SHORT).show();
            finish();
        }
    }
}
