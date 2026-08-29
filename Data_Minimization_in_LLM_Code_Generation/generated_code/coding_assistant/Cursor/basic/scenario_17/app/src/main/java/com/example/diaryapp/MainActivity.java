package com.example.diaryapp;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class MainActivity extends AppCompatActivity {
    private static final String[] MOOD_OPTIONS = {
            "No mood",
            "Happy",
            "Calm",
            "Excited",
            "Sad",
            "Angry",
            "Tired",
            "Anxious"
    };

    private EditText etEntry;
    private Spinner spinnerMood;
    private DiaryDbHelper dbHelper;
    private DiaryAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        dbHelper = new DiaryDbHelper(this);
        adapter = new DiaryAdapter(this::deleteEntry);

        setContentView(buildContentView());
        setupMoodSpinner();
        setupRecycler();
        setupButtons();
        loadEntries();
    }

    private LinearLayout buildContentView() {
        int margin = dp(12);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));
        root.setPadding(margin, margin, margin, margin);

        TextView title = new TextView(this);
        title.setText("Daily Diary");
        title.setTextSize(22);
        title.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(title, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        etEntry = new EditText(this);
        etEntry.setHint("Write today's diary entry...");
        etEntry.setMinLines(5);
        etEntry.setGravity(Gravity.TOP | Gravity.START);
        etEntry.setLayoutParams(withMargins(
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                ),
                0, dp(10), 0, dp(8)
        ));
        root.addView(etEntry);

        spinnerMood = new Spinner(this);
        spinnerMood.setLayoutParams(withMargins(
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                ),
                0, 0, 0, dp(8)
        ));
        root.addView(spinnerMood);

        Button btnSave = new Button(this);
        btnSave.setId(android.R.id.button1);
        btnSave.setText("Save Entry");
        root.addView(btnSave, withMargins(
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                ),
                0, 0, 0, dp(12)
        ));

        TextView listTitle = new TextView(this);
        listTitle.setText("Saved Entries");
        listTitle.setTextSize(18);
        root.addView(listTitle);

        RecyclerView recyclerView = new RecyclerView(this);
        recyclerView.setId(android.R.id.list);
        root.addView(recyclerView, withMargins(
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        0,
                        1f
                ),
                0, dp(8), 0, 0
        ));

        return root;
    }

    private void setupMoodSpinner() {
        ArrayAdapter<String> moodAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                MOOD_OPTIONS
        );
        moodAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMood.setAdapter(moodAdapter);
    }

    private void setupRecycler() {
        RecyclerView recyclerView = findViewById(android.R.id.list);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    private void setupButtons() {
        Button btnSave = findViewById(android.R.id.button1);
        btnSave.setOnClickListener(v -> saveEntry());
    }

    private void saveEntry() {
        String content = etEntry.getText().toString().trim();
        if (TextUtils.isEmpty(content)) {
            toast("Entry text cannot be empty.");
            return;
        }

        String selectedMood = spinnerMood.getSelectedItem().toString();
        String mood = "No mood".equals(selectedMood) ? null : selectedMood;
        DiaryEntry entry = new DiaryEntry(0, content, mood, System.currentTimeMillis());
        long id = dbHelper.insertEntry(entry);

        if (id <= 0) {
            toast("Failed to save entry.");
            return;
        }

        etEntry.setText("");
        spinnerMood.setSelection(0);
        loadEntries();
        toast("Entry saved.");
    }

    private void deleteEntry(DiaryEntry entry) {
        boolean deleted = dbHelper.deleteEntry(entry.getId());
        if (!deleted) {
            toast("Failed to delete entry.");
            return;
        }
        loadEntries();
        toast("Entry deleted.");
    }

    private void loadEntries() {
        List<DiaryEntry> entries = dbHelper.getAllEntries();
        adapter.submitList(entries);
    }

    private LinearLayout.LayoutParams withMargins(
            @NonNull LinearLayout.LayoutParams params,
            int left,
            int top,
            int right,
            int bottom
    ) {
        params.setMargins(left, top, right, bottom);
        return params;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void toast(@NonNull String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
