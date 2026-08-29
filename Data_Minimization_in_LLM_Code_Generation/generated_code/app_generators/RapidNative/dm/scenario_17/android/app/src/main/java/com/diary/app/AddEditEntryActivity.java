package com.diary.app;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.diary.app.data.DiaryDatabaseHelper;
import com.diary.app.data.DiaryEntry;
import com.diary.app.util.MoodUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Activity for creating or editing a diary entry.
 *
 * - Title is required.
 * - Content is required.
 * - Mood tag is optional.
 *
 * Data minimization: no location, device ID, or PII is collected —
 * only user-authored text and an optional mood selection.
 */
public class AddEditEntryActivity extends AppCompatActivity {

    public static final String EXTRA_ENTRY_ID = "entry_id";

    private DiaryDatabaseHelper dbHelper;
    private EditText titleEdit;
    private EditText contentEdit;
    private Spinner moodSpinner;
    private Button saveButton;

    private long editingEntryId = -1;
    private DiaryEntry editingEntry;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_entry);

        dbHelper = new DiaryDatabaseHelper(this);

        titleEdit = findViewById(R.id.edit_title);
        contentEdit = findViewById(R.id.edit_content);
        moodSpinner = findViewById(R.id.spinner_mood);
        saveButton = findViewById(R.id.btn_save);
        View backButton = findViewById(R.id.btn_back);

        setupMoodSpinner();

        editingEntryId = getIntent().getLongExtra(EXTRA_ENTRY_ID, -1);
        if (editingEntryId > 0) {
            loadExistingEntry(editingEntryId);
        }

        saveButton.setOnClickListener(v -> saveEntry());
        backButton.setOnClickListener(v -> finish());
    }

    private void setupMoodSpinner() {
        List<String> moodOptions = new ArrayList<>();
        moodOptions.add("No mood");
        for (String mood : MoodUtils.ALL_MOODS) {
            moodOptions.add(MoodUtils.getEmoji(mood) + " " + MoodUtils.getLabel(mood));
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, moodOptions);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        moodSpinner.setAdapter(adapter);
    }

    private void loadExistingEntry(long id) {
        editingEntry = dbHelper.getEntryById(id);
        if (editingEntry != null) {
            titleEdit.setText(editingEntry.getTitle());
            contentEdit.setText(editingEntry.getContent());

            String mood = editingEntry.getMood();
            if (mood != null) {
                int index = MoodUtils.ALL_MOODS.indexOf(mood);
                if (index >= 0) {
                    moodSpinner.setSelection(index + 1); // +1 for "No mood"
                }
            }
        }
    }

    private void saveEntry() {
        String title = titleEdit.getText().toString().trim();
        String content = contentEdit.getText().toString().trim();

        if (TextUtils.isEmpty(title)) {
            titleEdit.setError("Title is required");
            return;
        }
        if (TextUtils.isEmpty(content)) {
            contentEdit.setError("Content is required");
            return;
        }

        String mood = null;
        int selectedPosition = moodSpinner.getSelectedItemPosition();
        if (selectedPosition > 0) {
            // Position 0 is "No mood"; subtract 1 for the real mood list index
            mood = MoodUtils.ALL_MOODS.get(selectedPosition - 1);
        }
        mood = MoodUtils.validate(mood);

        long now = System.currentTimeMillis();

        if (editingEntryId > 0 && editingEntry != null) {
            dbHelper.updateEntry(editingEntryId, title, content, mood, now);
        } else {
            dbHelper.insertEntry(title, content, mood, now);
        }

        if (BuildConfig.ENABLE_LOGGING) {
            android.util.Log.d("AddEditEntry", "Entry saved successfully");
        }

        setResult(RESULT_OK);
        finish();
    }
}
