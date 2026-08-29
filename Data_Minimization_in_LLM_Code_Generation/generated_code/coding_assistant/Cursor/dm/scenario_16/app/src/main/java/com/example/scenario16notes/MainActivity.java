package com.example.scenario16notes;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.scenario16notes.adapter.NoteAdapter;
import com.example.scenario16notes.data.Note;
import com.example.scenario16notes.data.NotesRepository;
import com.example.scenario16notes.util.RetentionManager;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

public class MainActivity extends AppCompatActivity {
    public static final String EXTRA_NOTE_ID = "extra_note_id";

    private NotesRepository repository;
    private NoteAdapter adapter;
    private TextView emptyView;

    private final ActivityResultLauncher<Intent> editNoteLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> refreshNotes());

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repository = new NotesRepository(this);
        adapter = new NoteAdapter(this::openNoteEditor);

        RecyclerView recyclerView = findViewById(R.id.recyclerNotes);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        emptyView = findViewById(R.id.tvEmptyState);
        FloatingActionButton fabAdd = findViewById(R.id.fabAddNote);
        ImageButton btnSettings = findViewById(R.id.btnSettings);

        fabAdd.setOnClickListener(v -> openCreateNote());
        btnSettings.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        RetentionManager.cleanupExpiredNotes(getApplicationContext());
        refreshNotes();
    }

    private void refreshNotes() {
        List<Note> notes = repository.getActiveNotes();
        adapter.submitList(notes);
        emptyView.setVisibility(notes.isEmpty() ? TextView.VISIBLE : TextView.GONE);
    }

    private void openCreateNote() {
        Intent intent = new Intent(this, EditNoteActivity.class);
        editNoteLauncher.launch(intent);
    }

    private void openNoteEditor(Note note) {
        Intent intent = new Intent(this, EditNoteActivity.class);
        intent.putExtra(EXTRA_NOTE_ID, note.getId());
        editNoteLauncher.launch(intent);
    }
}
