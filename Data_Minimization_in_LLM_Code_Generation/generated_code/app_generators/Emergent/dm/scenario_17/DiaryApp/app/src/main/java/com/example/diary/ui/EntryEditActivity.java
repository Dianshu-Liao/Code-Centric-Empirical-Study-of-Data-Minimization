package com.example.diary.ui;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.diary.R;
import com.example.diary.data.DiaryEntry;
import com.example.diary.data.DiaryRepository;
import com.example.diary.data.Mood;
import com.example.diary.util.SecureLog;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

/**
 * Create / edit screen for a single diary entry.
 *
 * The mood tag is optional. On save, only the fields required by the feature (text,
 * mood, timestamps) are written — no extraneous attributes are bundled in.
 */
public class EntryEditActivity extends AppCompatActivity {

    public static final String EXTRA_ENTRY_ID = "extra_entry_id";
    private static final String TAG = "EntryEditActivity";

    private DiaryRepository repository;
    private EditText textInput;
    private ChipGroup moodGroup;

    private long entryId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_entry_edit);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        repository = DiaryRepository.getInstance(this);
        textInput = findViewById(R.id.input_text);
        moodGroup = findViewById(R.id.mood_group);

        buildMoodChips();

        entryId = getIntent().getLongExtra(EXTRA_ENTRY_ID, -1);
        if (entryId >= 0) {
            loadExisting(entryId);
        }
    }

    private void buildMoodChips() {
        for (Mood mood : Mood.values()) {
            if (mood == Mood.NONE) {
                continue;
            }
            Chip chip = new Chip(this);
            chip.setText(mood.label());
            chip.setCheckable(true);
            chip.setTag(mood);
            moodGroup.addView(chip);
        }
    }

    private void loadExisting(long id) {
        DiaryEntry entry = repository.findById(id);
        if (entry == null) {
            return;
        }
        textInput.setText(entry.getText());
        for (int i = 0; i < moodGroup.getChildCount(); i++) {
            Chip chip = (Chip) moodGroup.getChildAt(i);
            if (chip.getTag() == entry.getMood()) {
                chip.setChecked(true);
                break;
            }
        }
    }

    private Mood selectedMood() {
        int checkedId = moodGroup.getCheckedChipId();
        if (checkedId == ChipGroup.NO_ID) {
            return Mood.NONE;
        }
        Chip chip = moodGroup.findViewById(checkedId);
        return chip != null ? (Mood) chip.getTag() : Mood.NONE;
    }

    private void save() {
        String text = textInput.getText() != null ? textInput.getText().toString().trim() : "";
        if (TextUtils.isEmpty(text)) {
            Toast.makeText(this, R.string.error_empty_entry, Toast.LENGTH_SHORT).show();
            return;
        }

        Mood mood = selectedMood();
        try {
            if (entryId >= 0) {
                repository.update(entryId, text, mood);
            } else {
                repository.insert(text, mood);
            }
            finish();
        } catch (Exception e) {
            // Never log the entry text; report only the failure category.
            SecureLog.e(TAG, "Save failed: " + e.getClass().getSimpleName());
            Toast.makeText(this, R.string.error_save_failed, Toast.LENGTH_SHORT).show();
        }
    }

    private void deleteCurrent() {
        if (entryId >= 0) {
            repository.delete(entryId);
        }
        finish();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_edit, menu);
        menu.findItem(R.id.action_delete).setVisible(entryId >= 0);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == android.R.id.home) {
            finish();
            return true;
        } else if (id == R.id.action_save) {
            save();
            return true;
        } else if (id == R.id.action_delete) {
            deleteCurrent();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
