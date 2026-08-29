package com.example.diary;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import java.util.ArrayList;
import java.util.List;

/**
 * Screen for creating a new entry or editing an existing one.
 */
public class EditEntryActivity extends AppCompatActivity {

    public static final String EXTRA_ID = "com.example.diary.EXTRA_ID";
    public static final String EXTRA_TEXT = "com.example.diary.EXTRA_TEXT";
    public static final String EXTRA_MOOD = "com.example.diary.EXTRA_MOOD";
    public static final String EXTRA_TIMESTAMP = "com.example.diary.EXTRA_TIMESTAMP";

    private DiaryViewModel viewModel;
    private EditText editText;
    private Spinner moodSpinner;

    private long entryId = -1;      // -1 means "new entry"
    private long entryTimestamp = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_entry);

        setSupportActionBar(findViewById(R.id.toolbar));
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        editText = findViewById(R.id.edit_text);
        moodSpinner = findViewById(R.id.spinner_mood);

        viewModel = new ViewModelProvider(this).get(DiaryViewModel.class);

        // Populate mood spinner from the Mood enum.
        final Mood[] moods = Mood.values();
        List<String> moodLabels = new ArrayList<>();
        for (Mood m : moods) {
            moodLabels.add(m.getDisplay());
        }
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, moodLabels);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        moodSpinner.setAdapter(spinnerAdapter);

        Bundle extras = getIntent().getExtras();
        if (extras != null && extras.containsKey(EXTRA_ID)) {
            setTitle(R.string.title_edit_entry);
            entryId = extras.getLong(EXTRA_ID, -1);
            entryTimestamp = extras.getLong(EXTRA_TIMESTAMP, System.currentTimeMillis());
            editText.setText(extras.getString(EXTRA_TEXT, ""));

            Mood current = Mood.fromName(extras.getString(EXTRA_MOOD, Mood.NONE.name()));
            for (int i = 0; i < moods.length; i++) {
                if (moods[i] == current) {
                    moodSpinner.setSelection(i);
                    break;
                }
            }
        } else {
            setTitle(R.string.title_new_entry);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_edit, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_save) {
            saveEntry();
            return true;
        } else if (id == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void saveEntry() {
        String text = editText.getText().toString().trim();
        if (TextUtils.isEmpty(text)) {
            Toast.makeText(this, R.string.error_empty_text, Toast.LENGTH_SHORT).show();
            return;
        }

        Mood mood = Mood.values()[moodSpinner.getSelectedItemPosition()];

        if (entryId == -1) {
            DiaryEntry entry = new DiaryEntry(text, mood.name(), System.currentTimeMillis());
            viewModel.insert(entry);
        } else {
            DiaryEntry entry = new DiaryEntry(text, mood.name(), entryTimestamp);
            entry.setId(entryId);
            viewModel.update(entry);
        }

        Toast.makeText(this, R.string.entry_saved, Toast.LENGTH_SHORT).show();
        finish();
    }
}
