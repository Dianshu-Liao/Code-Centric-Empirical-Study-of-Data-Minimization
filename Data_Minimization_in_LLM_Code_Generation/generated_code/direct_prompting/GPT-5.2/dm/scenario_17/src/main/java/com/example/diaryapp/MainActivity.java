package com.example.diaryapp;

import android.os.Bundle;
import android.text.TextUtils;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.diaryapp.data.AppDatabase;
import com.example.diaryapp.data.DiaryEntry;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private TextInputEditText entryText;
    private TextInputEditText moodText;
    private MaterialButton saveButton;
    private MaterialButton clearMoodButton;
    private RecyclerView recycler;

    private DiaryEntryAdapter adapter;

    private AppDatabase db;
    private final ExecutorService io = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        entryText = findViewById(R.id.entryText);
        moodText = findViewById(R.id.moodText);
        saveButton = findViewById(R.id.saveButton);
        clearMoodButton = findViewById(R.id.clearMoodButton);
        recycler = findViewById(R.id.recycler);

        db = AppDatabase.getInstance(getApplicationContext());

        adapter = new DiaryEntryAdapter(new DiaryEntryAdapter.Listener() {
            @Override
            public void onDeleteClicked(DiaryEntry entry) {
                io.execute(() -> {
                    db.diaryDao().deleteById(entry.id);
                    loadEntries();
                });
            }
        });

        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);

        saveButton.setOnClickListener(v -> {
            String body = safeTrim(entryText.getText() == null ? null : entryText.getText().toString());
            String mood = safeTrim(moodText.getText() == null ? null : moodText.getText().toString());

            if (TextUtils.isEmpty(body)) {
                Snackbar.make(v, R.string.msg_empty_entry, Snackbar.LENGTH_SHORT).show();
                return;
            }

            // Data minimization: store only what is needed (text + optional mood + timestamp).
            DiaryEntry entry = DiaryEntry.create(body, TextUtils.isEmpty(mood) ? null : mood);

            io.execute(() -> {
                db.diaryDao().insert(entry);
                runOnUiThread(() -> {
                    entryText.setText("");
                    // keep mood for convenience; user can clear explicitly
                });
                loadEntries();
            });
        });

        clearMoodButton.setOnClickListener(v -> moodText.setText(""));

        loadEntries();
    }

    private void loadEntries() {
        io.execute(() -> {
            // Data minimization: explicit projection via Room @Query selecting only needed columns.
            List<DiaryEntry> entries = db.diaryDao().listRecent(200);
            runOnUiThread(() -> adapter.submit(entries));
        });
    }

    private static String safeTrim(String s) {
        return s == null ? "" : s.trim();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        io.shutdown();
    }
}
