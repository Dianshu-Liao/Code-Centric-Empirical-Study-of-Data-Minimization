package com.diary.app;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

public class AddEditEntryActivity extends AppCompatActivity {

    private DiaryDatabaseHelper dbHelper;
    private EditText etTitle, etContent;
    private AutoCompleteTextView actvMood;
    private MaterialButton btnSave;
    private MaterialToolbar toolbar;
    private long entryId = -1;
    private boolean isEditMode = false;

    private static final String[] MOODS = {
            "happy", "sad", "angry", "excited", "neutral", "tired", "grateful", "anxious"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_entry);

        dbHelper = new DiaryDatabaseHelper(this);
        etTitle = findViewById(R.id.et_title);
        etContent = findViewById(R.id.et_content);
        actvMood = findViewById(R.id.actv_mood);
        btnSave = findViewById(R.id.btn_save);
        toolbar = findViewById(R.id.toolbar);

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        ArrayAdapter<String> moodAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, MOODS);
        actvMood.setAdapter(moodAdapter);

        entryId = getIntent().getLongExtra("entry_id", -1);
        if (entryId != -1) {
            isEditMode = true;
            toolbar.setTitle("Edit Entry");
            btnSave.setText("Update Entry");
            loadEntry(entryId);
        } else {
            toolbar.setTitle("New Entry");
            btnSave.setText("Save Entry");
        }

        btnSave.setOnClickListener(v -> saveEntry());
    }

    private void loadEntry(long id) {
        DiaryEntry entry = dbHelper.getEntry(id);
        if (entry != null) {
            etTitle.setText(entry.getTitle());
            etContent.setText(entry.getContent());
            if (entry.getMood() != null) {
                actvMood.setText(entry.getMood(), false);
            }
        }
    }

    private void saveEntry() {
        String title = etTitle.getText().toString().trim();
        String content = etContent.getText().toString().trim();
        String mood = actvMood.getText().toString().trim();

        if (title.isEmpty()) {
            etTitle.setError("Title is required");
            return;
        }
        if (content.isEmpty()) {
            etContent.setError("Content is required");
            return;
        }

        if (mood.isEmpty()) {
            mood = null;
        }

        if (isEditMode) {
            DiaryEntry entry = dbHelper.getEntry(entryId);
            if (entry != null) {
                entry.setTitle(title);
                entry.setContent(content);
                entry.setMood(mood);
                dbHelper.updateEntry(entry);
                Toast.makeText(this, "Entry updated", Toast.LENGTH_SHORT).show();
            }
        } else {
            DiaryEntry entry = new DiaryEntry(title, content, mood);
            dbHelper.insertEntry(entry);
            Toast.makeText(this, "Entry saved", Toast.LENGTH_SHORT).show();
        }

        finish();
    }
}
