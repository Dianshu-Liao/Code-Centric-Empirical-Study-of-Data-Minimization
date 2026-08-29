package com.example.diaryapp;

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.Locale;

public class EntryActivity extends AppCompatActivity {

    public static final String EXTRA_ENTRY = "com.example.diaryapp.ENTRY";

    private EditText contentEditText;
    private Spinner moodSpinner;
    private TextView dateTextView;
    private Button saveButton;
    private DatabaseHelper db;
    private DiaryEntry currentEntry;
    private boolean isEditMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_entry);

        db = new DatabaseHelper(this);
        contentEditText = findViewById(R.id.contentEditText);
        moodSpinner = findViewById(R.id.moodSpinner);
        dateTextView = findViewById(R.id.dateTextView);
        saveButton = findViewById(R.id.saveButton);

        setupSpinner();

        if (getIntent().hasExtra(EXTRA_ENTRY)) {
            currentEntry = (DiaryEntry) getIntent().getSerializableExtra(EXTRA_ENTRY);
            isEditMode = true;
            populateFields();
        } else {
            isEditMode = false;
            currentEntry = new DiaryEntry();
            String currentDate = new SimpleDateFormat("MMMM d, yyyy", Locale.getDefault()).format(new Date());
            dateTextView.setText(currentDate);
        }

        saveButton.setOnClickListener(v -> saveEntry());
    }

    private void setupSpinner() {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(this,
                R.array.moods_array, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        moodSpinner.setAdapter(adapter);
    }

    private void populateFields() {
        if (currentEntry != null) {
            dateTextView.setText(currentEntry.getDate());
            contentEditText.setText(currentEntry.getContent());
            String[] moods = getResources().getStringArray(R.array.moods_array);
            int moodPosition = Arrays.asList(moods).indexOf(currentEntry.getMood());
            if (moodPosition >= 0) {
                moodSpinner.setSelection(moodPosition);
            }
        }
    }

    private void saveEntry() {
        String content = contentEditText.getText().toString().trim();
        if (content.isEmpty()) {
            contentEditText.setError("Content cannot be empty");
            return;
        }

        String mood = moodSpinner.getSelectedItem().toString();

        currentEntry.setContent(content);
        currentEntry.setMood(mood);

        if (isEditMode) {
            db.updateEntry(currentEntry);
        } else {
            String currentDate = new SimpleDateFormat("MMMM d, yyyy", Locale.getDefault()).format(new Date());
            currentEntry.setDate(currentDate);
            db.addEntry(currentEntry);
        }

        Toast.makeText(this, R.string.entry_saved, Toast.LENGTH_SHORT).show();
        finish();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        if (isEditMode) {
            getMenuInflater().inflate(R.menu.menu_entry, menu);
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_delete) {
            showDeleteConfirmationDialog();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showDeleteConfirmationDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_entry)
                .setMessage(R.string.confirm_delete)
                .setPositiveButton(R.string.yes, (dialog, which) -> deleteEntry())
                .setNegativeButton(R.string.no, null)
                .show();
    }

    private void deleteEntry() {
        db.deleteEntry(currentEntry);
        Toast.makeText(this, R.string.entry_deleted, Toast.LENGTH_SHORT).show();
        finish();
    }
}
