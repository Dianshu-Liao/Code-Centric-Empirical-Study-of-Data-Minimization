package com.example;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity implements NotesAdapter.OnNoteClickListener {

    private NotesDatabaseHelper dbHelper;
    private EncryptionManager encryptionManager;
    private KeyStoreHelper keyStoreHelper;

    private RecyclerView recyclerView;
    private NotesAdapter adapter;
    private TextView tvEmptyState;
    private EditText etSearch;
    private FloatingActionButton fabAddNote;

    private List<Note> allNotes = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        keyStoreHelper = new KeyStoreHelper();
        encryptionManager = new EncryptionManager(keyStoreHelper);
        dbHelper = new NotesDatabaseHelper(this);

        initViews();
        setupRecyclerView();
        setupSearch();
        loadNotes();
    }

    private void initViews() {
        recyclerView = findViewById(R.id.recyclerViewNotes);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        etSearch = findViewById(R.id.etSearch);
        fabAddNote = findViewById(R.id.fabAddNote);

        fabAddNote.setOnClickListener(v -> showAddOrEditNoteDialog(null));
    }

    private void setupRecyclerView() {
        adapter = new NotesAdapter(encryptionManager, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    private void setupSearch() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterNotes(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void loadNotes() {
        allNotes = dbHelper.getAllNotes();
        filterNotes(etSearch.getText() != null ? etSearch.getText().toString() : "");
    }

    private void filterNotes(String query) {
        if (query.trim().isEmpty()) {
            adapter.setNotes(allNotes);
            updateEmptyState(allNotes.isEmpty());
            return;
        }

        List<Note> filteredList = new ArrayList<>();
        String lowerQuery = query.toLowerCase().trim();

        for (Note note : allNotes) {
            boolean matchesTitle = note.getTitle() != null && note.getTitle().toLowerCase().contains(lowerQuery);
            boolean matchesContent = false;

            try {
                String decrypted = encryptionManager.decrypt(note.getEncryptedContent(), note.getIv());
                matchesContent = decrypted.toLowerCase().contains(lowerQuery);
            } catch (Exception ignored) {}

            if (matchesTitle || matchesContent) {
                filteredList.add(note);
            }
        }

        adapter.setNotes(filteredList);
        updateEmptyState(filteredList.isEmpty());
    }

    private void updateEmptyState(boolean isEmpty) {
        if (isEmpty) {
            tvEmptyState.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            tvEmptyState.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    private void showAddOrEditNoteDialog(Note noteToEdit) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_note, null);

        TextView tvDialogTitle = dialogView.findViewById(R.id.tvDialogTitle);
        EditText etNoteTitle = dialogView.findViewById(R.id.etNoteTitle);
        EditText etNoteContent = dialogView.findViewById(R.id.etNoteContent);

        if (noteToEdit != null) {
            tvDialogTitle.setText("Edit Encrypted Note");
            etNoteTitle.setText(noteToEdit.getTitle());
            try {
                String decrypted = encryptionManager.decrypt(noteToEdit.getEncryptedContent(), noteToEdit.getIv());
                etNoteContent.setText(decrypted);
            } catch (Exception e) {
                Toast.makeText(this, "Failed to decrypt note content", Toast.LENGTH_SHORT).show();
            }
        }

        builder.setView(dialogView)
                .setPositiveButton("Save", (dialog, which) -> {
                    String title = etNoteTitle.getText().toString().trim();
                    String content = etNoteContent.getText().toString().trim();

                    if (title.isEmpty()) {
                        title = "Untitled Note";
                    }

                    try {
                        EncryptionManager.EncryptedData encryptedData = encryptionManager.encrypt(content);

                        if (noteToEdit == null) {
                            Note newNote = new Note(title, encryptedData.getCipherText(), encryptedData.getIv());
                            dbHelper.addNote(newNote);
                            Toast.makeText(this, "Note encrypted and saved!", Toast.LENGTH_SHORT).show();
                        } else {
                            noteToEdit.setTitle(title);
                            noteToEdit.setEncryptedContent(encryptedData.getCipherText());
                            noteToEdit.setIv(encryptedData.getIv());
                            noteToEdit.setTimestamp(System.currentTimeMillis());
                            dbHelper.updateNote(noteToEdit);
                            Toast.makeText(this, "Note updated & re-encrypted!", Toast.LENGTH_SHORT).show();
                        }
                        loadNotes();
                    } catch (Exception e) {
                        Toast.makeText(this, "Encryption error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .create()
                .show();
    }

    @Override
    public void onNoteClick(Note note) {
        showAddOrEditNoteDialog(note);
    }

    @Override
    public void onDeleteClick(Note note) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Note")
                .setMessage("Are you sure you want to delete this encrypted note?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    dbHelper.deleteNote(note.getId());
                    loadNotes();
                    Toast.makeText(this, "Note deleted", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
