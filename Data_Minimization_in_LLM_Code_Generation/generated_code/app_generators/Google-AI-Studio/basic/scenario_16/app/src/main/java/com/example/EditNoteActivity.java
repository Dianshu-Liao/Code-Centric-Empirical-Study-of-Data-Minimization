package com.example;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

public class EditNoteActivity extends AppCompatActivity {

    private NoteViewModel noteViewModel;
    private EditText etTitle, etContent;
    private ChipGroup chipGroupCategories;
    private ImageButton btnPin, btnDelete, btnSave, btnBack;
    private View viewSelectedColor;

    private int noteId = -1;
    private boolean isPinned = false;
    private int selectedColorHex = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_note);

        noteViewModel = new ViewModelProvider(this).get(NoteViewModel.class);

        etTitle = findViewById(R.id.etEditTitle);
        etContent = findViewById(R.id.etEditContent);
        chipGroupCategories = findViewById(R.id.chipGroupEditCategories);
        btnPin = findViewById(R.id.btnEditPin);
        btnDelete = findViewById(R.id.btnEditDelete);
        btnSave = findViewById(R.id.btnEditSave);
        btnBack = findViewById(R.id.btnEditBack);
        viewSelectedColor = findViewById(R.id.viewSelectedColor);

        // Check if editing existing note
        Intent intent = getIntent();
        if (intent.hasExtra("NOTE_ID")) {
            noteId = intent.getIntExtra("NOTE_ID", -1);
            etTitle.setText(intent.getStringExtra("NOTE_TITLE"));
            etContent.setText(intent.getStringExtra("NOTE_CONTENT"));
            isPinned = intent.getBooleanExtra("NOTE_PINNED", false);
            selectedColorHex = intent.getIntExtra("NOTE_COLOR", 0);
            String category = intent.getStringExtra("NOTE_CATEGORY");
            setSelectedCategoryChip(category);
            btnDelete.setVisibility(View.VISIBLE);
        } else {
            btnDelete.setVisibility(View.GONE);
        }

        updatePinIcon();
        updateColorIndicator();

        btnPin.setOnClickListener(v -> {
            isPinned = !isPinned;
            updatePinIcon();
        });

        btnBack.setOnClickListener(v -> finish());

        btnSave.setOnClickListener(v -> saveNote());

        btnDelete.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.delete)
                    .setMessage(R.string.confirm_delete)
                    .setPositiveButton(R.string.delete, (d, w) -> {
                        if (noteId != -1) {
                            Note noteToDelete = new Note("", "", "", 0, false, 0);
                            noteToDelete.setId(noteId);
                            noteViewModel.delete(noteToDelete);
                            Toast.makeText(this, "Note deleted", Toast.LENGTH_SHORT).show();
                        }
                        finish();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        setupColorPickers();
    }

    private void updatePinIcon() {
        btnPin.setImageResource(isPinned ? android.R.drawable.btn_star_big_on : android.R.drawable.btn_star_big_off);
    }

    private void updateColorIndicator() {
        if (selectedColorHex != 0) {
            viewSelectedColor.setBackgroundColor(selectedColorHex);
        } else {
            viewSelectedColor.setBackgroundColor(Color.TRANSPARENT);
        }
    }

    private String getSelectedCategory() {
        int checkedId = chipGroupCategories.getCheckedChipId();
        if (checkedId == R.id.chipEditWork) return "Work";
        if (checkedId == R.id.chipEditIdeas) return "Ideas";
        if (checkedId == R.id.chipEditTasks) return "Tasks";
        return "Personal";
    }

    private void setSelectedCategoryChip(String category) {
        if ("Work".equalsIgnoreCase(category)) chipGroupCategories.check(R.id.chipEditWork);
        else if ("Ideas".equalsIgnoreCase(category)) chipGroupCategories.check(R.id.chipEditIdeas);
        else if ("Tasks".equalsIgnoreCase(category)) chipGroupCategories.check(R.id.chipEditTasks);
        else chipGroupCategories.check(R.id.chipEditPersonal);
    }

    private void setupColorPickers() {
        findViewById(R.id.colorDefault).setOnClickListener(v -> { selectedColorHex = 0; updateColorIndicator(); });
        findViewById(R.id.colorRed).setOnClickListener(v -> { selectedColorHex = Color.parseColor("#FFCDD2"); updateColorIndicator(); });
        findViewById(R.id.colorBlue).setOnClickListener(v -> { selectedColorHex = Color.parseColor("#BBDEFB"); updateColorIndicator(); });
        findViewById(R.id.colorGreen).setOnClickListener(v -> { selectedColorHex = Color.parseColor("#C8E6C9"); updateColorIndicator(); });
        findViewById(R.id.colorYellow).setOnClickListener(v -> { selectedColorHex = Color.parseColor("#FFF9C4"); updateColorIndicator(); });
        findViewById(R.id.colorPurple).setOnClickListener(v -> { selectedColorHex = Color.parseColor("#E1BEE7"); updateColorIndicator(); });
    }

    private void saveNote() {
        String title = etTitle.getText().toString().trim();
        String content = etContent.getText().toString().trim();

        if (title.isEmpty() && content.isEmpty()) {
            Toast.makeText(this, "Cannot save empty note", Toast.LENGTH_SHORT).show();
            return;
        }

        String category = getSelectedCategory();
        long timestamp = System.currentTimeMillis();

        Note note = new Note(title, content, category, timestamp, isPinned, selectedColorHex);

        if (noteId != -1) {
            note.setId(noteId);
            noteViewModel.update(note);
            Toast.makeText(this, "Note updated", Toast.LENGTH_SHORT).show();
        } else {
            noteViewModel.insert(note);
            Toast.makeText(this, "Note saved", Toast.LENGTH_SHORT).show();
        }

        finish();
    }
}
