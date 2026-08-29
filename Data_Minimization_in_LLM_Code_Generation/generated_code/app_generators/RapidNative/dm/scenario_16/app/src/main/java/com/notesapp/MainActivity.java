package com.notesapp;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.notesapp.adapter.NoteAdapter;
import com.notesapp.data.NoteDao;
import com.notesapp.data.NotesDatabaseHelper;
import com.notesapp.model.Note;
import com.notesapp.security.CryptoManager;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity implements NoteAdapter.OnNoteClickListener {

    private RecyclerView recyclerView;
    private TextView emptyView;
    private NoteAdapter adapter;
    private NoteDao noteDao;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final ActivityResultLauncher<Intent> editNoteLauncher =
        registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> loadNotes());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize crypto and database on a background thread
        executor.execute(() -> {
            try {
                CryptoManager.getInstance().initKey();
            } catch (GeneralSecurityException | IOException e) {
                // Encryption unavailable — app still functions with degraded security
            }
            NotesDatabaseHelper dbHelper = NotesDatabaseHelper.getInstance(this);
            noteDao = new NoteDao(dbHelper.getWritableDatabase(), CryptoManager.getInstance());
            mainHandler.post(this::setupUI);
        });
    }

    private void setupUI() {
        recyclerView = findViewById(R.id.recycler_notes);
        emptyView = findViewById(R.id.text_empty);
        FloatingActionButton fabAdd = findViewById(R.id.fab_add);
        View btnSearch = findViewById(R.id.btn_search);
        View btnSettings = findViewById(R.id.btn_settings);

        adapter = new NoteAdapter();
        adapter.setOnNoteClickListener(this);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        fabAdd.setOnClickListener(v -> openEditNote(-1));
        btnSearch.setOnClickListener(v -> {
            // Search placeholder — launches full note list for now
            Snackbar.make(recyclerView, R.string.search, Snackbar.LENGTH_SHORT).show();
        });
        btnSettings.setOnClickListener(v -> {
            Intent intent = new Intent(this, SettingsActivity.class);
            startActivity(intent);
        });

        loadNotes();
    }

    private void loadNotes() {
        if (noteDao == null) return;

        executor.execute(() -> {
            List<Note> notes = noteDao.listNotes(0, 500);
            int count = notes.size();
            mainHandler.post(() -> {
                adapter.setNotes(notes);
                if (count == 0) {
                    emptyView.setVisibility(View.VISIBLE);
                    recyclerView.setVisibility(View.GONE);
                } else {
                    emptyView.setVisibility(View.GONE);
                    recyclerView.setVisibility(View.VISIBLE);
                }
            });
        });
    }

    private void openEditNote(long noteId) {
        Intent intent = new Intent(this, EditNoteActivity.class);
        intent.putExtra(EditNoteActivity.EXTRA_NOTE_ID, noteId);
        editNoteLauncher.launch(intent);
    }

    @Override
    public void onNoteClick(Note note) {
        openEditNote(note.getId());
    }

    @Override
    public void onNoteLongClick(Note note) {
        new MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_confirm_title)
            .setMessage(R.string.delete_confirm_message)
            .setPositiveButton(R.string.delete, (dialog, which) -> deleteNote(note.getId()))
            .setNegativeButton(R.string.cancel, null)
            .show();
    }

    private void deleteNote(long noteId) {
        executor.execute(() -> {
            noteDao.delete(noteId);
            mainHandler.post(this::loadNotes);
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
