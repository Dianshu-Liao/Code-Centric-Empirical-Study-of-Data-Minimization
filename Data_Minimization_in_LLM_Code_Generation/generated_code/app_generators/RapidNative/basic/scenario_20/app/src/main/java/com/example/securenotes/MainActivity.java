package com.example.securenotes;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private NoteDatabaseHelper dbHelper;
    private NoteAdapter adapter;
    private RecyclerView recyclerView;
    private FloatingActionButton fab;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Ensure master encryption key exists in hardware-backed keystore
        KeyStoreHelper.generateKeyIfNeeded();

        dbHelper = new NoteDatabaseHelper(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        recyclerView = findViewById(R.id.recycler_view);
        fab = findViewById(R.id.fab_add);

        adapter = new NoteAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        adapter.setOnNoteClickListener(note -> {
            Intent intent = new Intent(MainActivity.this, NoteDetailActivity.class);
            intent.putExtra("note_id", note.getId());
            startActivity(intent);
        });

        adapter.setOnNoteLongClickListener(note -> showDeleteDialog(note));

        fab.setOnClickListener(v -> showAddNoteDialog());

        loadNotes();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadNotes();
    }

    private void loadNotes() {
        List<Note> notes = dbHelper.getAllNotes();
        adapter.setNotes(notes);

        if (notes.isEmpty()) {
            findViewById(R.id.empty_state).setVisibility(android.view.View.VISIBLE);
            recyclerView.setVisibility(android.view.View.GONE);
        } else {
            findViewById(R.id.empty_state).setVisibility(android.view.View.GONE);
            recyclerView.setVisibility(android.view.View.VISIBLE);
        }
    }

    private void showAddNoteDialog() {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        input.setMinLines(4);
        input.setHint(R.string.type_your_note);

        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        input.setPadding(padding, padding, padding, padding);

        new AlertDialog.Builder(this)
                .setTitle(R.string.new_note)
                .setView(input)
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    String plaintext = input.getText().toString().trim();
                    if (plaintext.isEmpty()) {
                        Toast.makeText(this, R.string.note_empty, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    try {
                        String ciphertext = KeyStoreHelper.encrypt(plaintext);
                        dbHelper.insert(ciphertext);
                        loadNotes();
                    } catch (Exception e) {
                        Toast.makeText(this,
                                getString(R.string.encryption_error, e.getMessage()),
                                Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void showDeleteDialog(Note note) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_note)
                .setMessage(R.string.delete_note_confirm)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    dbHelper.delete(note.getId());
                    loadNotes();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}
