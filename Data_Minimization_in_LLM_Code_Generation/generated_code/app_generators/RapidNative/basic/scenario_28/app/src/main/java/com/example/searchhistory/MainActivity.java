package com.example.searchhistory;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private EditText editSearch;
    private ImageButton buttonClearAll;
    private RecyclerView recyclerHistory;
    private RecyclerView recyclerSuggestions;
    private LinearLayout layoutEmpty;
    private LinearLayout layoutHistoryHeader;
    private TextView textResultCount;

    private SearchHistoryDatabaseHelper dbHelper;
    private SearchAdapter historyAdapter;
    private SearchAdapter suggestionsAdapter;

    private boolean isShowingSuggestions = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = SearchHistoryDatabaseHelper.getInstance(this);

        bindViews();
        setupHistoryRecycler();
        setupSuggestionsRecycler();
        setupSearchInput();
        setupClearButton();
        loadHistory();
    }

    private void bindViews() {
        editSearch = findViewById(R.id.edit_search);
        buttonClearAll = findViewById(R.id.button_clear_all);
        recyclerHistory = findViewById(R.id.recycler_history);
        recyclerSuggestions = findViewById(R.id.recycler_suggestions);
        layoutEmpty = findViewById(R.id.layout_empty);
        layoutHistoryHeader = findViewById(R.id.layout_history_header);
        textResultCount = findViewById(R.id.text_result_count);
    }

    private void setupHistoryRecycler() {
        historyAdapter = new SearchAdapter();
        recyclerHistory.setLayoutManager(new LinearLayoutManager(this));
        recyclerHistory.setAdapter(historyAdapter);

        historyAdapter.setOnItemClickListener(item -> {
            editSearch.setText(item.getQuery());
            editSearch.setSelection(item.getQuery().length());
            performSearch(item.getQuery());
        });

        historyAdapter.setOnDeleteClickListener(item -> {
            dbHelper.deleteEntry(item.getId());
            historyAdapter.removeItem(item);
            updateEmptyState();
            updateResultCount();
        });
    }

    private void setupSuggestionsRecycler() {
        suggestionsAdapter = new SearchAdapter();
        recyclerSuggestions.setLayoutManager(new LinearLayoutManager(this));
        recyclerSuggestions.setAdapter(suggestionsAdapter);

        suggestionsAdapter.setOnItemClickListener(item -> {
            editSearch.setText(item.getQuery());
            editSearch.setSelection(item.getQuery().length());
            hideSuggestions();
            performSearch(item.getQuery());
        });

        suggestionsAdapter.setOnDeleteClickListener(item -> {
            dbHelper.deleteEntry(item.getId());
            suggestionsAdapter.removeItem(item);
        });
    }

    private void setupSearchInput() {
        editSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String input = s.toString().trim();
                if (!input.isEmpty()) {
                    showSuggestions(input);
                } else {
                    hideSuggestions();
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        editSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                String query = editSearch.getText().toString().trim();
                if (!query.isEmpty()) {
                    hideSuggestions();
                    performSearch(query);
                }
                return true;
            }
            return false;
        });

        editSearch.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                String input = editSearch.getText().toString().trim();
                if (!input.isEmpty()) {
                    showSuggestions(input);
                }
            } else {
                // Delay hiding so click on suggestion registers
                editSearch.postDelayed(() -> hideSuggestions(), 200);
            }
        });
    }

    private void setupClearButton() {
        buttonClearAll.setOnClickListener(v -> {
            if (dbHelper.getHistoryCount() == 0) {
                Toast.makeText(this, "No history to clear", Toast.LENGTH_SHORT).show();
                return;
            }
            new AlertDialog.Builder(this)
                    .setTitle("Clear Search History")
                    .setMessage("Delete all your recent searches?")
                    .setPositiveButton("Clear", (dialog, which) -> {
                        dbHelper.clearAllHistory();
                        historyAdapter.clear();
                        suggestionsAdapter.clear();
                        updateEmptyState();
                        updateResultCount();
                        Toast.makeText(this, "History cleared", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }

    private void showSuggestions(String prefix) {
        List<String> suggestions = dbHelper.getSuggestions(prefix, 5);
        if (suggestions.isEmpty()) {
            hideSuggestions();
            return;
        }

        List<SearchItem> items = new ArrayList<>();
        for (int i = 0; i < suggestions.size(); i++) {
            items.add(new SearchItem(-1, suggestions.get(i), 0));
        }
        suggestionsAdapter.setItems(items);

        isShowingSuggestions = true;
        recyclerSuggestions.setVisibility(View.VISIBLE);
        recyclerHistory.setVisibility(View.GONE);
        layoutEmpty.setVisibility(View.GONE);
        layoutHistoryHeader.setVisibility(View.GONE);
    }

    private void hideSuggestions() {
        isShowingSuggestions = false;
        recyclerSuggestions.setVisibility(View.GONE);
        recyclerHistory.setVisibility(View.VISIBLE);
        layoutHistoryHeader.setVisibility(View.VISIBLE);
        updateEmptyState();
    }

    private void performSearch(String query) {
        dbHelper.insertOrUpdateQuery(query);
        loadHistory();

        // Simulate a search action — in a real app this would trigger
        // a network call or content filtering
        Toast.makeText(this, "Searching: " + query, Toast.LENGTH_SHORT).show();

        // Clear focus and dismiss keyboard
        editSearch.clearFocus();
    }

    private void loadHistory() {
        List<SearchItem> history = dbHelper.getSearchHistory(50);
        historyAdapter.setItems(history);
        updateEmptyState();
        updateResultCount();
    }

    private void updateEmptyState() {
        if (isShowingSuggestions) return;

        boolean empty = historyAdapter.getItemCount() == 0;
        layoutEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        recyclerHistory.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void updateResultCount() {
        int count = historyAdapter.getItemCount();
        if (count > 0) {
            textResultCount.setText(count + " saved");
            textResultCount.setVisibility(View.VISIBLE);
        } else {
            textResultCount.setVisibility(View.GONE);
        }
    }
}
