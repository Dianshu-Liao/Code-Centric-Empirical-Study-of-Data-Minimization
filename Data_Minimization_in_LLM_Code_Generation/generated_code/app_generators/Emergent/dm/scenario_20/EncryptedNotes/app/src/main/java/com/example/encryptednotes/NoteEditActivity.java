package com.example.encryptednotes;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.encryptednotes.crypto.CryptoManager;
import com.example.encryptednotes.data.Note;
import com.example.encryptednotes.data.NoteRepository;
import com.example.encryptednotes.util.SecureLog;

/**
 * Create / edit / delete a single note. All persistence goes through
 * {@link NoteRepository}, so titles and bodies are encrypted with AES-GCM
 * before they touch disk and decrypted only inside the authenticated window.
 */
public class NoteEditActivity extends AppCompatActivity {

    public static final String EXTRA_NOTE_ID = "note_id";
    private static final String TAG = "NoteEdit";

    private NoteRepository repository;
    private EditText titleInput;
    private EditText bodyInput;
    private long noteId = 0L;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_note_edit);

        repository = new NoteRepository(this);
        titleInput = findViewById(R.id.title_input);
        bodyInput = findViewById(R.id.body_input);

        noteId = getIntent().getLongExtra(EXTRA_NOTE_ID, 0L);

        Button saveButton = findViewById(R.id.save_button);
        saveButton.setOnClickListener(v -> save());

        Button deleteButton = findViewById(R.id.delete_button);
        deleteButton.setVisibility(noteId == 0L ? View.GONE : View.VISIBLE);
        deleteButton.setOnClickListener(v -> deleteNote());

        if (noteId != 0L) {
            loadNote();
        }
    }

    private void loadNote() {
        try {
            Note note = repository.getNote(noteId);
            if (note != null) {
                titleInput.setText(note.title);
                bodyInput.setText(note.body);
            }
        } catch (Exception e) {
            handleCryptoError(e);
        }
    }

    private void save() {
        String title = titleInput.getText().toString().trim();
        String body = bodyInput.getText().toString();
        if (TextUtils.isEmpty(title)) {
            titleInput.setError(getString(R.string.title_required));
            return;
        }
        try {
            if (noteId == 0L) {
                repository.insert(title, body);
            } else {
                repository.update(noteId, title, body);
            }
            finish();
        } catch (Exception e) {
            handleCryptoError(e);
        }
    }

    private void deleteNote() {
        repository.delete(noteId);
        finish();
    }

    private void handleCryptoError(Exception e) {
        if (CryptoManager.isAuthRequired(e)) {
            SecureLog.d(TAG, "Session expired while editing");
            Toast.makeText(this, R.string.session_expired, Toast.LENGTH_SHORT).show();
            finish();   // return to list -> lock screen
        } else {
            SecureLog.e(TAG, "Crypto operation failed");
            Toast.makeText(this, R.string.unlock_error, Toast.LENGTH_SHORT).show();
        }
    }
}
