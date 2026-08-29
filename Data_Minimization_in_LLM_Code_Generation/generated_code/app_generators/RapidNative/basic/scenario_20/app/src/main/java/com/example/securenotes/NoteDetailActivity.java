package com.example.securenotes;

import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class NoteDetailActivity extends AppCompatActivity {

    private NoteDatabaseHelper dbHelper;
    private Note note;
    private TextView contentText;
    private TextView dateText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_note_detail);

        dbHelper = new NoteDatabaseHelper(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        contentText = findViewById(R.id.note_content);
        dateText = findViewById(R.id.note_date);

        long noteId = getIntent().getLongExtra("note_id", -1);
        if (noteId == -1) {
            finish();
            return;
        }

        note = dbHelper.getNoteById(noteId);
        if (note == null) {
            finish();
            return;
        }

        findViewById(R.id.btn_edit).setOnClickListener(v -> showEditDialog());
        findViewById(R.id.btn_delete).setOnClickListener(v -> showDeleteDialog());

        displayNote();
    }

    private void displayNote() {
        try {
            String plaintext = KeyStoreHelper.decrypt(note.getEncryptedContent());
            contentText.setText(plaintext);
        } catch (Exception e) {
            contentText.setText(getString(R.string.decryption_failed));
        }

        SimpleDateFormat sdf = new SimpleDateFormat("MMMM dd, yyyy  HH:mm", Locale.getDefault());
        dateText.setText(sdf.format(new Date(note.getCreatedAt())));
    }

    private void showEditDialog() {
        String plaintext;
        try {
            plaintext = KeyStoreHelper.decrypt(note.getEncryptedContent());
        } catch (Exception e) {
            plaintext = "";
        }

        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        input.setMinLines(6);
        input.setText(plaintext);
        input.setSelection(plaintext.length());

        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        input.setPadding(padding, padding, padding, padding);

        new AlertDialog.Builder(this)
                .setTitle(R.string.edit_note)
                .setView(input)
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    String newPlaintext = input.getText().toString().trim();
                    if (newPlaintext.isEmpty()) {
                        Toast.makeText(this, R.string.note_empty, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    try {
                        String ciphertext = KeyStoreHelper.encrypt(newPlaintext);
                        dbHelper.update(note.getId(), ciphertext);
                        note = dbHelper.getNoteById(note.getId());
                        displayNote();
                    } catch (Exception e) {
                        Toast.makeText(this,
                                getString(R.string.encryption_error, e.getMessage()),
                                Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void showDeleteDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_note)
                .setMessage(R.string.delete_note_confirm)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    dbHelper.delete(note.getId());
                    finish();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}
