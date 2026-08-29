package com.example.notesapp;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.notesapp.db.NotesDbHelper;
import com.example.notesapp.model.Note;

/**
 * Screen for creating a new note or editing an existing one.
 */
public class EditNoteActivity extends AppCompatActivity {

    public static final String EXTRA_NOTE_ID = "extra_note_id";

    private NotesDbHelper dbHelper;
    private EditText titleInput;
    private EditText contentInput;

    private long noteId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_note);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        dbHelper = NotesDbHelper.getInstance(this);
        titleInput = findViewById(R.id.input_title);
        contentInput = findViewById(R.id.input_content);

        noteId = getIntent().getLongExtra(EXTRA_NOTE_ID, -1);
        if (noteId != -1) {
            setTitle(R.string.title_edit_note);
            Note note = dbHelper.getNote(noteId);
            if (note != null) {
                titleInput.setText(note.getTitle());
                contentInput.setText(note.getContent());
            }
        } else {
            setTitle(R.string.title_new_note);
        }
    }

    private void saveNote() {
        String title = titleInput.getText().toString().trim();
        String content = contentInput.getText().toString().trim();

        if (TextUtils.isEmpty(title) && TextUtils.isEmpty(content)) {
            Toast.makeText(this, R.string.msg_empty_note, Toast.LENGTH_SHORT).show();
            return;
        }

        Note note = new Note();
        note.setTitle(title);
        note.setContent(content);
        note.setUpdatedAt(System.currentTimeMillis());

        if (noteId == -1) {
            dbHelper.insertNote(note);
        } else {
            note.setId(noteId);
            dbHelper.updateNote(note);
        }

        Toast.makeText(this, R.string.msg_note_saved, Toast.LENGTH_SHORT).show();
        finish();
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.title_delete_note)
                .setMessage(R.string.msg_delete_confirm)
                .setPositiveButton(R.string.action_delete, (dialog, which) -> {
                    dbHelper.deleteNote(noteId);
                    Toast.makeText(this, R.string.msg_note_deleted, Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_edit_note, menu);
        menu.findItem(R.id.action_delete).setVisible(noteId != -1);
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
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
