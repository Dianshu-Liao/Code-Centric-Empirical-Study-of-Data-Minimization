package com.example.localnotes;

import android.content.Intent;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class MainActivity extends AppCompatActivity {
    private NotesDbHelper dbHelper;
    private SettingsManager settingsManager;
    private NoteAdapter noteAdapter;
    private TextView headerText;

    private final ActivityResultLauncher<Intent> editNoteLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    refreshNotes();
                }
            });

    private final ActivityResultLauncher<Intent> settingsLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    refreshNotes();
                    Toast.makeText(this, "Settings updated.", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        dbHelper = new NotesDbHelper(this);
        settingsManager = new SettingsManager(this);
        setTitle("Local Notes");
        setContentView(buildView());
        refreshNotes();
    }

    private View buildView() {
        int spacing = dp(10);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(spacing, spacing, spacing, spacing);
        root.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        Button addButton = new Button(this);
        addButton.setText("New Note");
        addButton.setOnClickListener(v -> openEditor(-1));
        topRow.addView(addButton, weightedParams(1f, spacing));

        Button settingsButton = new Button(this);
        settingsButton.setText("Settings");
        settingsButton.setOnClickListener(v -> openSettings());
        topRow.addView(settingsButton, weightedParams(1f, 0));

        headerText = new TextView(this);
        headerText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        LinearLayout.LayoutParams headerParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        headerParams.topMargin = spacing;
        headerText.setLayoutParams(headerParams);

        RecyclerView recyclerView = new RecyclerView(this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        noteAdapter = new NoteAdapter(new NoteAdapter.Listener() {
            @Override
            public void onClick(Note note) {
                openEditor(note.getId());
            }

            @Override
            public void onLongClick(Note note) {
                confirmDelete(note);
            }
        });
        recyclerView.setAdapter(noteAdapter);
        LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0
        );
        listParams.topMargin = spacing;
        listParams.weight = 1f;
        recyclerView.setLayoutParams(listParams);

        root.addView(topRow);
        root.addView(headerText);
        root.addView(recyclerView);
        return root;
    }

    private void refreshNotes() {
        boolean newestFirst = settingsManager.isSortNewestFirst();
        int textSizeSp = settingsManager.getTextSizeSp();
        List<Note> notes = dbHelper.getAllNotes(newestFirst);

        noteAdapter.setTextSizeSp(textSizeSp);
        noteAdapter.submit(notes);

        String sortLabel = newestFirst ? "Newest first" : "Oldest first";
        headerText.setText("Total notes: " + notes.size() + " | Sort: " + sortLabel + " | Text size: " + textSizeSp + "sp");
    }

    private void openEditor(long noteId) {
        Intent intent = new Intent(this, EditNoteActivity.class);
        if (noteId > 0) {
            intent.putExtra(EditNoteActivity.EXTRA_NOTE_ID, noteId);
        }
        editNoteLauncher.launch(intent);
    }

    private void openSettings() {
        settingsLauncher.launch(new Intent(this, SettingsActivity.class));
    }

    private void confirmDelete(Note note) {
        new AlertDialog.Builder(this)
                .setTitle("Delete note")
                .setMessage("Delete \"" + note.getTitle() + "\"?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {
                    int rows = dbHelper.deleteNote(note.getId());
                    if (rows > 0) {
                        Toast.makeText(this, "Note deleted.", Toast.LENGTH_SHORT).show();
                        refreshNotes();
                    } else {
                        Toast.makeText(this, "Delete failed.", Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private LinearLayout.LayoutParams weightedParams(float weight, int rightMargin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.weight = weight;
        params.rightMargin = rightMargin;
        return params;
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value,
                getResources().getDisplayMetrics()
        );
    }
}
