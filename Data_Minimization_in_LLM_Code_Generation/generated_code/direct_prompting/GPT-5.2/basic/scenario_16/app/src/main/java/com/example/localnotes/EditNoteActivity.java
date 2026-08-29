package com.example.localnotes;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

public class EditNoteActivity extends AppCompatActivity {

    public static final String EXTRA_NOTE_ID = "note_id";

    private NotesDbHelper db;
    private long noteId = -1;

    private EditText titleEdit;
    private EditText bodyEdit;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_note);

        db = new NotesDbHelper(this);

        titleEdit = findViewById(R.id.editTitle);
        bodyEdit = findViewById(R.id.editBody);

        noteId = getIntent().getLongExtra(EXTRA_NOTE_ID, -1);
        if (noteId != -1) {
            Note n = db.getNote(noteId);
            if (n != null) {
                titleEdit.setText(n.title);
                bodyEdit.setText(n.body);
                setTitle(R.string.edit_note);
            } else {
                setTitle(R.string.new_note);
            }
        } else {
            setTitle(R.string.new_note);
        }

        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_edit, menu);
        if (noteId == -1) {
            MenuItem delete = menu.findItem(R.id.action_delete);
            if (delete != null) delete.setVisible(false);
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == android.R.id.home) {
            finish();
            return true;
        } else if (id == R.id.action_save) {
            save();
            return true;
        } else if (id == R.id.action_delete) {
            confirmDelete();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void save() {
        String title = titleEdit.getText().toString().trim();
        String body = bodyEdit.getText().toString().trim();

        if (TextUtils.isEmpty(title) && TextUtils.isEmpty(body)) {
            Toast.makeText(this, R.string.empty_note_not_saved, Toast.LENGTH_SHORT).show();
            return;
        }

        if (noteId == -1) {
            long id = db.insertNote(title, body);
            if (id != -1) {
                finish();
            } else {
                Toast.makeText(this, R.string.save_failed, Toast.LENGTH_SHORT).show();
            }
        } else {
            boolean ok = db.updateNote(noteId, title, body);
            if (ok) {
                finish();
            } else {
                Toast.makeText(this, R.string.save_failed, Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_note)
                .setMessage(R.string.delete_note_confirm)
                .setPositiveButton(R.string.delete, (d, w) -> {
                    db.deleteNote(noteId);
                    finish();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}
