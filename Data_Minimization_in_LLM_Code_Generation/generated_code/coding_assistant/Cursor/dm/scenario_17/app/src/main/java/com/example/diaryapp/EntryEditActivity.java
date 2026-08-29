package com.example.diaryapp;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class EntryEditActivity extends AppCompatActivity {
    public static final String EXTRA_ENTRY_ID = "extra_entry_id";

    private static final String[] MOOD_OPTIONS = new String[]{
            "None", "Happy", "Neutral", "Sad", "Anxious", "Excited", "Tired"
    };

    private DiaryRepository repository;
    private EditText etDate;
    private EditText etContent;
    private Spinner spinnerMood;
    private Button btnDelete;
    private long editingEntryId = -1L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_entry_edit);

        repository = new DiaryRepository(this);
        etDate = findViewById(R.id.et_date);
        etContent = findViewById(R.id.et_content);
        spinnerMood = findViewById(R.id.spinner_mood);
        Button btnSave = findViewById(R.id.btn_save);
        btnDelete = findViewById(R.id.btn_delete);

        ArrayAdapter<String> moodAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                MOOD_OPTIONS
        );
        moodAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMood.setAdapter(moodAdapter);

        btnSave.setOnClickListener(v -> saveEntry());
        btnDelete.setOnClickListener(v -> confirmDelete());

        editingEntryId = getIntent().getLongExtra(EXTRA_ENTRY_ID, -1L);
        if (editingEntryId > 0) {
            loadEntry(editingEntryId);
            btnDelete.setVisibility(View.VISIBLE);
        } else {
            etDate.setText(todayDate());
            btnDelete.setVisibility(View.GONE);
        }
    }

    private void loadEntry(long id) {
        DiaryEntry entry = repository.getEntryById(id);
        if (entry == null) {
            Toast.makeText(this, R.string.not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        etDate.setText(entry.getEntryDate());
        etContent.setText(entry.getContent());
        setMoodSelection(entry.getMoodTag());
    }

    private void setMoodSelection(String mood) {
        String safeMood = (mood == null || mood.trim().isEmpty()) ? "None" : mood;
        for (int i = 0; i < MOOD_OPTIONS.length; i++) {
            if (MOOD_OPTIONS[i].equalsIgnoreCase(safeMood)) {
                spinnerMood.setSelection(i);
                return;
            }
        }
        spinnerMood.setSelection(0);
    }

    private void saveEntry() {
        String date = etDate.getText().toString().trim();
        String content = etContent.getText().toString().trim();
        String mood = String.valueOf(spinnerMood.getSelectedItem());

        if (TextUtils.isEmpty(date) || TextUtils.isEmpty(content)) {
            Toast.makeText(this, R.string.validation_error, Toast.LENGTH_SHORT).show();
            return;
        }

        if (editingEntryId > 0) {
            repository.updateEntry(editingEntryId, date, mood, content);
        } else {
            repository.insertEntry(date, mood, content);
        }
        setResult(RESULT_OK);
        finish();
    }

    private void confirmDelete() {
        if (editingEntryId <= 0) {
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_title)
                .setMessage(R.string.delete_message)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    repository.deleteEntry(editingEntryId);
                    setResult(RESULT_OK);
                    finish();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private String todayDate() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }
}
