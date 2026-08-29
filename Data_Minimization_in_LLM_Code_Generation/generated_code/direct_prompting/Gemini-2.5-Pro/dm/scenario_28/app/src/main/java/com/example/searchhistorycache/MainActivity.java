package com.example.searchhistorycache;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.searchhistorycache.db.SearchHistoryContract;
import com.example.searchhistorycache.db.SearchHistoryDbHelper;
import com.google.android.material.textfield.TextInputEditText;

public class MainActivity extends AppCompatActivity implements SearchHistoryAdapter.OnHistoryItemClickListener {

    private TextInputEditText searchEditText;
    private SearchHistoryDbHelper dbHelper;
    private SearchHistoryAdapter adapter;
    private RecyclerView historyRecyclerView;
    private TextView emptyHistoryTextView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = new SearchHistoryDbHelper(this);

        searchEditText = findViewById(R.id.search_edit_text);
        Button searchButton = findViewById(R.id.search_button);
        Button clearHistoryButton = findViewById(R.id.clear_history_button);
        historyRecyclerView = findViewById(R.id.history_recycler_view);
        emptyHistoryTextView = findViewById(R.id.empty_history_text);

        setupRecyclerView();

        searchButton.setOnClickListener(v -> performSearch());

        searchEditText.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch();
                return true;
            }
            return false;
        });

        clearHistoryButton.setOnClickListener(v -> clearSearchHistory());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadSearchHistory();
    }

    private void setupRecyclerView() {
        adapter = new SearchHistoryAdapter(null, this);
        historyRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        historyRecyclerView.setAdapter(adapter);
    }

    private void performSearch() {
        String query = searchEditText.getText().toString().trim();
        if (!query.isEmpty()) {
            saveSearchQuery(query);
            loadSearchHistory();
            // In a real app, you would now execute the search (e.g., API call)
            Toast.makeText(this, "Searching for: " + query, Toast.LENGTH_SHORT).show();
            searchEditText.setText("");
        }
    }

    private void saveSearchQuery(String query) {
        try (SQLiteDatabase db = dbHelper.getWritableDatabase()) {
            // To prevent duplicates, first delete any existing entry with the same query.
            String selection = SearchHistoryContract.HistoryEntry.COLUMN_NAME_QUERY + " = ?";
            String[] selectionArgs = { query };
            db.delete(SearchHistoryContract.HistoryEntry.TABLE_NAME, selection, selectionArgs);

            // Then, insert the new query at the top of the history.
            ContentValues values = new ContentValues();
            values.put(SearchHistoryContract.HistoryEntry.COLUMN_NAME_QUERY, query);
            db.insert(SearchHistoryContract.HistoryEntry.TABLE_NAME, null, values);
        }
    }

    private void loadSearchHistory() {
        try (SQLiteDatabase db = dbHelper.getReadableDatabase()) {
            // Explicitly define the columns to retrieve, adhering to data minimization.
            String[] projection = {
                SearchHistoryContract.HistoryEntry._ID,
                SearchHistoryContract.HistoryEntry.COLUMN_NAME_QUERY
            };

            // Order by ID descending to get the most recent searches first.
            // Limit the results to avoid loading an excessive amount of data.
            String sortOrder = SearchHistoryContract.HistoryEntry._ID + " DESC";
            String limit = "20";

            Cursor cursor = db.query(
                SearchHistoryContract.HistoryEntry.TABLE_NAME,
                projection,
                null,
                null,
                null,
                null,
                sortOrder,
                limit
            );

            adapter.swapCursor(cursor);
            updateEmptyViewVisibility();
        }
    }

    private void clearSearchHistory() {
        try (SQLiteDatabase db = dbHelper.getWritableDatabase()) {
            db.delete(SearchHistoryContract.HistoryEntry.TABLE_NAME, null, null);
            loadSearchHistory();
        }
    }

    private void updateEmptyViewVisibility() {
        if (adapter.getItemCount() == 0) {
            historyRecyclerView.setVisibility(View.GONE);
            emptyHistoryTextView.setVisibility(View.VISIBLE);
        } else {
            historyRecyclerView.setVisibility(View.VISIBLE);
            emptyHistoryTextView.setVisibility(View.GONE);
        }
    }

    @Override
    public void onHistoryItemClick(String query) {
        searchEditText.setText(query);
        searchEditText.setSelection(query.length()); // Move cursor to the end
    }
}
