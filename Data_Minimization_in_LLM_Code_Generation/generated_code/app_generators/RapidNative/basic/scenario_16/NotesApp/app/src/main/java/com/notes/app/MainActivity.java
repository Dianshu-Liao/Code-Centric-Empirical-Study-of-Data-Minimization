package com.notes.app;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.notes.app.adapter.NoteAdapter;
import com.notes.app.data.AppSettings;
import com.notes.app.data.Note;

public class MainActivity extends AppCompatActivity {

    private static final int EDIT_NOTE_REQUEST = 1;

    private NoteAdapter adapter;
    private NoteViewModel viewModel;
    private AppSettings settings;
    private TextView emptyView;
    private TextView noteCountText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        settings = new AppSettings(this);
        viewModel = new ViewModelProvider(this).get(NoteViewModel.class);

        emptyView = findViewById(R.id.empty_view);
        noteCountText = findViewById(R.id.note_count);
        EditText searchInput = findViewById(R.id.search_input);
        RecyclerView recyclerView = findViewById(R.id.notes_recycler);
        FloatingActionButton fab = findViewById(R.id.fab_add);

        adapter = new NoteAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        adapter.setOnNoteClickListener(note -> {
            Intent intent = new Intent(MainActivity.this, NoteEditorActivity.class);
            intent.putExtra("note_id", note.getId());
            startActivityForResult(intent, EDIT_NOTE_REQUEST);
        });

        adapter.setOnNoteLongClickListener(note -> showDeleteDialog(note));

        fab.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, NoteEditorActivity.class);
            intent.putExtra("note_id", -1L);
            startActivityForResult(intent, EDIT_NOTE_REQUEST);
        });

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                viewModel.searchNotes(s.toString().trim());
            }
        });

        observeNotes();
    }

    private void observeNotes() {
        viewModel.getNotes().observe(this, notes -> {
            adapter.setNotes(notes);
            updateEmptyState(notes.size());
        });
    }

    private void updateEmptyState(int count) {
        if (count == 0) {
            emptyView.setVisibility(android.view.View.VISIBLE);
            noteCountText.setVisibility(android.view.View.GONE);
        } else {
            emptyView.setVisibility(android.view.View.GONE);
            noteCountText.setVisibility(android.view.View.VISIBLE);
            noteCountText.setText(count + " note" + (count != 1 ? "s" : ""));
        }
    }

    private void showDeleteDialog(Note note) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Note")
                .setMessage("Delete \"" + (note.getTitle().isEmpty() ? "Untitled" : note.getTitle()) + "\"?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> viewModel.deleteNote(note))
                .show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == EDIT_NOTE_REQUEST) {
            viewModel.refreshNotes();
        }
    }
}
