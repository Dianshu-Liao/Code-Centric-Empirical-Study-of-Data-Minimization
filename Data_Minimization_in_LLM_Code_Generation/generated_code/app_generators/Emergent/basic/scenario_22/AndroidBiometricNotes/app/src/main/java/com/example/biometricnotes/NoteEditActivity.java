package com.example.biometricnotes;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import com.example.biometricnotes.data.Note;
import com.example.biometricnotes.viewmodel.NotesViewModel;

/**
 * Create a new note or edit an existing one. Pass EXTRA_NOTE_ID to edit.
 */
public class NoteEditActivity extends AppCompatActivity {

    public static final String EXTRA_NOTE_ID = "extra_note_id";

    private NotesViewModel viewModel;
    private EditText titleInput;
    private EditText contentInput;

    private long noteId = -1;
    private Note existingNote;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_note_edit);

        Toolbar toolbar = findViewById(R.id.edit_toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        titleInput = findViewById(R.id.title_input);
        contentInput = findViewById(R.id.content_input);

        viewModel = new ViewModelProvider(this).get(NotesViewModel.class);

        noteId = getIntent().getLongExtra(EXTRA_NOTE_ID, -1);
        if (noteId != -1) {
            setTitle(R.string.title_edit_note);
            viewModel.getNoteById(noteId).observe(this, new Observer<Note>() {
                @Override
                public void onChanged(Note note) {
                    if (note != null && existingNote == null) {
                        existingNote = note;
                        titleInput.setText(note.getTitle());
                        contentInput.setText(note.getContent());
                    }
                }
            });
        } else {
            setTitle(R.string.title_new_note);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_note_edit, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_save) {
            saveNote();
            return true;
        } else if (id == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void saveNote() {
        String title = titleInput.getText().toString().trim();
        String content = contentInput.getText().toString().trim();

        if (TextUtils.isEmpty(title) && TextUtils.isEmpty(content)) {
            Toast.makeText(this, R.string.error_empty_note, Toast.LENGTH_SHORT).show();
            return;
        }

        if (TextUtils.isEmpty(title)) {
            title = getString(R.string.default_title);
        }

        long now = System.currentTimeMillis();

        if (existingNote != null) {
            existingNote.setTitle(title);
            existingNote.setContent(content);
            existingNote.setUpdatedAt(now);
            viewModel.update(existingNote);
        } else {
            Note note = new Note(title, content, now, now);
            viewModel.insert(note);
        }

        Toast.makeText(this, R.string.note_saved, Toast.LENGTH_SHORT).show();
        finish();
    }
}
