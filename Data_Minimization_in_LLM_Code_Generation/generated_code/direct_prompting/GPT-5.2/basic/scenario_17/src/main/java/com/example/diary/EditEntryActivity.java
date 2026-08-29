package com.example.diary;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class EditEntryActivity extends AppCompatActivity {

    public static final String EXTRA_ENTRY_ID = "entry_id";

    private DiaryDbHelper db;
    private long entryId = -1;

    private TextView dateView;
    private Spinner moodSpinner;
    private EditText entryEdit;

    private static final String[] MOODS = new String[]{
            "None", "Happy", "Sad", "Angry", "Anxious", "Calm", "Excited", "Tired"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_entry);

        db = new DiaryDbHelper(this);

        dateView = findViewById(R.id.dateView);
        moodSpinner = findViewById(R.id.moodSpinner);
        entryEdit = findViewById(R.id.entryEdit);
        Button saveButton = findViewById(R.id.saveButton);
        Button deleteButton = findViewById(R.id.deleteButton);

        ArrayAdapter<String> moodAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, MOODS
        );
        moodSpinner.setAdapter(moodAdapter);

        entryId = getIntent().getLongExtra(EXTRA_ENTRY_ID, -1);

        if (entryId != -1) {
            DiaryEntry e = db.getEntry(entryId);
            if (e != null) {
                dateView.setText(formatDateTime(e.createdAt));
                entryEdit.setText(e.text);
                int idx = indexOfMood(e.mood);
                moodSpinner.setSelection(Math.max(0, idx));
            } else {
                dateView.setText(formatDateTime(System.currentTimeMillis()));
                deleteButton.setEnabled(false);
            }
        } else {
            dateView.setText(formatDateTime(System.currentTimeMillis()));
            deleteButton.setEnabled(false);
        }

        saveButton.setOnClickListener(v -> save());
        deleteButton.setOnClickListener(v -> {
            if (entryId != -1) {
                db.deleteEntry(entryId);
            }
            finish();
        });
    }

    private void save() {
        String text = entryEdit.getText().toString().trim();
        String mood = (String) moodSpinner.getSelectedItem();
        if ("None".equals(mood)) mood = null;

        if (TextUtils.isEmpty(text)) {
            Toast.makeText(this, "Entry text cannot be empty.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (entryId == -1) {
            long now = System.currentTimeMillis();
            long id = db.insertEntry(now, text, mood);
            if (id == -1) {
                Toast.makeText(this, "Failed to save.", Toast.LENGTH_SHORT).show();
                return;
            }
            entryId = id;
        } else {
            boolean ok = db.updateEntry(entryId, text, mood);
            if (!ok) {
                Toast.makeText(this, "Failed to update.", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        finish();
    }

    private int indexOfMood(String mood) {
        if (mood == null) return 0;
        for (int i = 0; i < MOODS.length; i++) {
            if (mood.equalsIgnoreCase(MOODS[i])) return i;
        }
        return 0;
    }

    private String formatDateTime(long millis) {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date(millis));
    }
}
