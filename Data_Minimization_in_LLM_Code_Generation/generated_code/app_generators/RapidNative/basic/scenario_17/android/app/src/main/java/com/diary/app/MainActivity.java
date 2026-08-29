package com.diary.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.SearchView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

public class MainActivity extends AppCompatActivity implements DiaryAdapter.OnEntryClickListener {

    private DiaryDatabaseHelper dbHelper;
    private DiaryAdapter adapter;
    private RecyclerView recyclerView;
    private TextView emptyView;
    private SearchView searchView;
    private ChipGroup chipGroup;
    private List<DiaryEntry> allEntries;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = new DiaryDatabaseHelper(this);
        recyclerView = findViewById(R.id.recycler_view);
        emptyView = findViewById(R.id.tv_empty);
        searchView = findViewById(R.id.search_view);
        chipGroup = findViewById(R.id.chip_group);
        FloatingActionButton fab = findViewById(R.id.fab_add);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new DiaryAdapter(this);
        recyclerView.setAdapter(adapter);

        fab.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddEditEntryActivity.class);
            startActivity(intent);
        });

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                performSearch(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                performSearch(newText);
                return true;
            }
        });

        searchView.setOnCloseListener(() -> {
            chipGroup.clearCheck();
            loadEntries();
            return false;
        });

        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                loadEntries();
            }
        });

        setupMoodChips();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadEntries();
    }

    private void loadEntries() {
        allEntries = dbHelper.getAllEntries();
        adapter.setEntries(allEntries);
        updateEmptyView();
    }

    private void performSearch(String query) {
        List<DiaryEntry> results;
        if (query == null || query.trim().isEmpty()) {
            results = allEntries != null ? allEntries : dbHelper.getAllEntries();
        } else {
            results = dbHelper.searchEntries(query.trim());
        }
        adapter.setEntries(results);
        updateEmptyView();
    }

    private void updateEmptyView() {
        if (adapter.getItemCount() == 0) {
            emptyView.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            emptyView.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    private void setupMoodChips() {
        String[] moods = {"happy", "sad", "angry", "excited", "neutral", "tired", "grateful", "anxious"};
        String[] emojis = {"\uD83D\uDE04 Happy", "\uD83D\uDE22 Sad", "\uD83D\uDE20 Angry",
                "\uD83E\uDD29 Excited", "\uD83D\uDE10 Neutral", "\uD83D\uDE2B Tired",
                "\uD83D\uDE4F Grateful", "\uD83D\uDE30 Anxious"};

        for (int i = 0; i < moods.length; i++) {
            Chip chip = new Chip(this);
            chip.setText(emojis[i]);
            chip.setTag(moods[i]);
            chip.setCheckable(true);
            chip.setChipBackgroundColorResource(R.color.chip_background);
            chipGroup.addView(chip);

            chip.setOnClickListener(v -> {
                String mood = (String) chip.getTag();
                if (chip.isChecked()) {
                    List<DiaryEntry> filtered = dbHelper.getEntriesByMood(mood);
                    adapter.setEntries(filtered);
                    updateEmptyView();
                } else {
                    loadEntries();
                }
            });
        }
    }

    @Override
    public void onEntryClick(DiaryEntry entry) {
        Intent intent = new Intent(MainActivity.this, ViewEntryActivity.class);
        intent.putExtra("entry_id", entry.getId());
        startActivity(intent);
    }

    @Override
    public void onEntryDelete(DiaryEntry entry) {
        dbHelper.deleteEntry(entry.getId());
        loadEntries();
    }
}
