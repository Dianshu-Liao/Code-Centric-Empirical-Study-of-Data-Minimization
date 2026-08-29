package com.example.securenotes;

import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.securenotes.data.Note;
import com.example.securenotes.data.NotesRepository;

/** Create / edit / delete a single note. Content is encrypted on save. */
public final class NoteEditActivity extends AppCompatActivity {

    public static final String EXTRA_NOTE_ID = "extra_note_id";

    private NotesRepository repository;
    private EditText titleField;
    private EditText bodyField;
    private long noteId = -1L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_note_edit);

        repository = new NotesRepository(this);
        titleField = findViewById(R.id.edit_title);
        bodyField = findViewById(R.id.edit_body);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        noteId = getIntent().getLongExtra(EXTRA_NOTE_ID, -1L);
        if (noteId > 0) {
            Note note = repository.getNote(noteId);
            if (note != null) {
                titleField.setText(note.title);
                bodyField.setText(note.body);
            }
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_edit, menu);
        // Hide delete for a not-yet-saved note.
        menu.findItem(R.id.action_delete).setVisible(noteId > 0);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_save) {
            save();
            return true;
        } else if (id == R.id.action_delete) {
            deleteNote();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void save() {
        String title = titleField.getText().toString().trim();
        String body = bodyField.getText().toString().trim();
        if (title.isEmpty() && body.isEmpty()) {
            finish();
            return;
        }
        if (noteId > 0) {
            repository.update(noteId, title, body);
        } else {
            repository.insert(title, body);
        }
        Toast.makeText(this, R.string.note_saved, Toast.LENGTH_SHORT).show();
        setResult(RESULT_OK);
        finish();
    }

    private void deleteNote() {
        if (noteId > 0) {
            repository.delete(noteId);
            Toast.makeText(this, R.string.note_deleted, Toast.LENGTH_SHORT).show();
        }
        setResult(RESULT_OK);
        finish();
    }
}
