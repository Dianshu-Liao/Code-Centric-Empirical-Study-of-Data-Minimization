package com.example.minnotes.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.minnotes.R;
import com.example.minnotes.data.Note;
import com.example.minnotes.data.NoteRepository;
import com.example.minnotes.data.SettingsRepository;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private NoteRepository noteRepository;
    private SettingsRepository settingsRepository;

    private TextView emptyView;
    private ListView listView;
    private ArrayAdapter<String> adapter;
    private final List<Note> notes = new ArrayList<>();
    private final List<String> titles = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        noteRepository = new NoteRepository(this);
        settingsRepository = new SettingsRepository(this);

        setContentView(R.layout.activity_main);

        emptyView = findViewById(R.id.emptyView);
        listView = findViewById(R.id.listView);
        Button addButton = findViewById(R.id.addButton);
        Button settingsButton = findViewById(R.id.settingsButton);

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, titles);
        listView.setAdapter(adapter);
        listView.setEmptyView(emptyView);

        addButton.setOnClickListener(v -> {
            Intent i = new Intent(MainActivity.this, EditNoteActivity.class);
            startActivity(i);
        });

        settingsButton.setOnClickListener(v -> {
            Intent i = new Intent(MainActivity.this, SettingsActivity.class);
            startActivity(i);
        });

        listView.setOnItemClickListener((AdapterView<?> parent, View view, int position, long id) -> {
            Note n = notes.get(position);
            Intent i = new Intent(MainActivity.this, EditNoteActivity.class);
            i.putExtra(EditNoteActivity.EXTRA_NOTE_ID, n.id);
            startActivity(i);
        });

        listView.setOnItemLongClickListener((parent, view, position, id) -> {
            Note n = notes.get(position);
            noteRepository.deleteNoteById(n.id);
            refresh();
            return true;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyUiFromSettings();
        refresh();
    }

    private void applyUiFromSettings() {
        float sizeSp = settingsRepository.getTextSizeSp();
        emptyView.setTextSize(sizeSp);
    }

    private void refresh() {
        notes.clear();
        titles.clear();

        // Data minimization: fetch only required columns for list.
        notes.addAll(noteRepository.listNotesForList());

        for (Note n : notes) {
            titles.add(n.title == null || n.title.trim().isEmpty() ? "(Untitled)" : n.title);
        }
        adapter.notifyDataSetChanged();
    }
}
