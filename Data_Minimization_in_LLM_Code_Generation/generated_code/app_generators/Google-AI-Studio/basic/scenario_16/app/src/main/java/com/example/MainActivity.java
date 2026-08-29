package com.example;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity implements NoteAdapter.OnNoteClickListener {

    private NoteViewModel noteViewModel;
    private NoteAdapter adapter;
    private SettingsManager settingsManager;

    private EditText etSearch;
    private TextView tvEmptyState;
    private ChipGroup categoryChipGroup;
    private List<Note> fullNoteList = new ArrayList<>();
    private String selectedCategory = "All";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        settingsManager = new SettingsManager(this);
        applyTheme();

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        RecyclerView recyclerView = findViewById(R.id.recyclerViewNotes);
        etSearch = findViewById(R.id.etSearch);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        categoryChipGroup = findViewById(R.id.chipGroupCategories);
        FloatingActionButton fabAdd = findViewById(R.id.fabAddNote);
        ImageButton btnSettings = findViewById(R.id.btnSettings);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NoteAdapter(this);
        adapter.setFontSizeSetting(settingsManager.getFontSize());
        recyclerView.setAdapter(adapter);

        noteViewModel = new ViewModelProvider(this).get(NoteViewModel.class);
        noteViewModel.setSortOrder(settingsManager.getSortOrder());

        noteViewModel.getNotes().observe(this, notes -> {
            fullNoteList = notes;
            filterAndDisplayNotes();
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                noteViewModel.setSearchQuery(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        categoryChipGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chipAll) {
                selectedCategory = "All";
            } else if (checkedId == R.id.chipPersonal) {
                selectedCategory = "Personal";
            } else if (checkedId == R.id.chipWork) {
                selectedCategory = "Work";
            } else if (checkedId == R.id.chipIdeas) {
                selectedCategory = "Ideas";
            } else if (checkedId == R.id.chipTasks) {
                selectedCategory = "Tasks";
            } else {
                selectedCategory = "All";
            }
            filterAndDisplayNotes();
        });

        fabAdd.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, EditNoteActivity.class);
            startActivity(intent);
        });

        btnSettings.setOnClickListener(v -> showSettingsDialog());
    }

    private void filterAndDisplayNotes() {
        if (fullNoteList == null) return;
        List<Note> filtered = new ArrayList<>();
        for (Note note : fullNoteList) {
            if ("All".equals(selectedCategory) || selectedCategory.equalsIgnoreCase(note.getCategory())) {
                filtered.add(note);
            }
        }
        adapter.submitList(filtered);
        if (filtered.isEmpty()) {
            tvEmptyState.setVisibility(View.VISIBLE);
        } else {
            tvEmptyState.setVisibility(View.GONE);
        }
    }

    @Override
    public void onNoteClick(Note note) {
        Intent intent = new Intent(MainActivity.this, EditNoteActivity.class);
        intent.putExtra("NOTE_ID", note.getId());
        intent.putExtra("NOTE_TITLE", note.getTitle());
        intent.putExtra("NOTE_CONTENT", note.getContent());
        intent.putExtra("NOTE_CATEGORY", note.getCategory());
        intent.putExtra("NOTE_PINNED", note.isPinned());
        intent.putExtra("NOTE_COLOR", note.getColorHex());
        startActivity(intent);
    }

    @Override
    public void onPinClick(Note note) {
        note.setPinned(!note.isPinned());
        noteViewModel.update(note);
    }

    private void applyTheme() {
        if (settingsManager.isDarkMode()) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        }
    }

    private void showSettingsDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_settings, null);
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setView(dialogView);
        AlertDialog dialog = builder.create();

        com.google.android.material.switchmaterial.SwitchMaterial switchDarkMode = dialogView.findViewById(R.id.switchDarkMode);
        ChipGroup chipGroupFont = dialogView.findViewById(R.id.chipGroupFont);
        ChipGroup chipGroupSort = dialogView.findViewById(R.id.chipGroupSort);
        View btnClearAll = dialogView.findViewById(R.id.btnClearAll);

        switchDarkMode.setChecked(settingsManager.isDarkMode());
        switchDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
            settingsManager.setDarkMode(isChecked);
            applyTheme();
            dialog.dismiss();
            recreate();
        });

        String currentFont = settingsManager.getFontSize();
        if ("small".equals(currentFont)) chipGroupFont.check(R.id.chipFontSmall);
        else if ("large".equals(currentFont)) chipGroupFont.check(R.id.chipFontLarge);
        else chipGroupFont.check(R.id.chipFontMedium);

        chipGroupFont.setOnCheckedChangeListener((group, checkedId) -> {
            String font = "medium";
            if (checkedId == R.id.chipFontSmall) font = "small";
            else if (checkedId == R.id.chipFontLarge) font = "large";
            settingsManager.setFontSize(font);
            adapter.setFontSizeSetting(font);
        });

        String currentSort = settingsManager.getSortOrder();
        if ("date_asc".equals(currentSort)) chipGroupSort.check(R.id.chipSortDateAsc);
        else if ("title_asc".equals(currentSort)) chipGroupSort.check(R.id.chipSortTitleAsc);
        else chipGroupSort.check(R.id.chipSortDateDesc);

        chipGroupSort.setOnCheckedChangeListener((group, checkedId) -> {
            String sort = "date_desc";
            if (checkedId == R.id.chipSortDateAsc) sort = "date_asc";
            else if (checkedId == R.id.chipSortTitleAsc) sort = "title_asc";
            settingsManager.setSortOrder(sort);
            noteViewModel.setSortOrder(sort);
        });

        btnClearAll.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.setting_clear_all)
                    .setMessage(R.string.confirm_clear_all)
                    .setPositiveButton(R.string.delete, (d, w) -> {
                        noteViewModel.deleteAllNotes();
                        Toast.makeText(this, "All notes cleared", Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        dialog.show();
    }
}
