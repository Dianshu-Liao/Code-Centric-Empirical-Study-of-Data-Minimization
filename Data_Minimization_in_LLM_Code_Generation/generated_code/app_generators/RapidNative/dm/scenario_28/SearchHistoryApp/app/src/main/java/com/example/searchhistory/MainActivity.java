package com.example.searchhistory;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.searchhistory.adapter.SearchHistoryAdapter;
import com.example.searchhistory.data.SearchHistoryDbHelper;
import com.example.searchhistory.util.RetentionManager;

import java.util.List;

/**
 * Main Activity — search interface with cached history.
 *
 * Permission: INTERNET is declared in the manifest, but network access
 * is only triggered on user-initiated search submission, never automatically.
 *
 * Data Minimization:
 * - No permissions requested at launch; INTERNET is only used when the
 *   user explicitly submits a search.
 * - Search history is stored locally only; no identifiers or PII.
 * - Logging is guarded by BuildConfig.DEBUG_LOG.
 * - Cleanup runs on cold start via RetentionManager.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    private EditText mSearchInput;
    private ImageButton mClearInputButton;
    private RecyclerView mHistoryRecyclerView;
    private TextView mEmptyStateText;
    private View mClearAllButton;

    private SearchHistoryDbHelper mDbHelper;
    private SearchHistoryAdapter mAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        mDbHelper = SearchHistoryDbHelper.getInstance(this);

        bindViews();
        setupRecyclerView();
        setupSearchInput();
        setupClearAllButton();
        loadSearchHistory();

        // Run retention cleanup on cold start (lazy, no user interruption)
        if (RetentionManager.isCleanupDue(this, 24 * 60 * 60 * 1000L)) {
            RetentionManager.performFullCleanup(this);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh history when returning to this activity
        loadSearchHistory();
    }

    // ---------------------------------------------------------------
    // View Setup
    // ---------------------------------------------------------------

    private void bindViews() {
        mSearchInput = findViewById(R.id.search_input);
        mClearInputButton = findViewById(R.id.button_clear_input);
        mHistoryRecyclerView = findViewById(R.id.recycler_history);
        mEmptyStateText = findViewById(R.id.text_empty_state);
        mClearAllButton = findViewById(R.id.button_clear_all);
    }

    private void setupRecyclerView() {
        mAdapter = new SearchHistoryAdapter();
        mHistoryRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        mHistoryRecyclerView.setAdapter(mAdapter);

        // Tapping a history item populates the search field and triggers search
        mAdapter.setOnItemClickListener(query -> {
            mSearchInput.setText(query);
            mSearchInput.setSelection(query.length());
            performSearch(query);
        });

        // Swipe-to-delete (via delete button) removes single entry
        mAdapter.setOnDeleteClickListener((query, position) -> {
            mDbHelper.deleteEntry(query);
            mAdapter.setData(mDbHelper.getRecentSearches(
                    com.example.searchhistory.data.SearchHistoryContract
                            .SearchHistoryEntry.MAX_HISTORY_ENTRIES));
            updateEmptyState();
        });
    }

    private void setupSearchInput() {
        // Clear button inside the search field
        mClearInputButton.setOnClickListener(v -> {
            mSearchInput.setText("");
            mClearInputButton.setVisibility(View.GONE);
        });

        // Show/hide clear button based on text content
        mSearchInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                mClearInputButton.setVisibility(
                        s.length() > 0 ? View.VISIBLE : View.GONE
                );
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {}
        });

        // Submit search on keyboard action
        mSearchInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                String query = mSearchInput.getText().toString().trim();
                if (!TextUtils.isEmpty(query)) {
                    performSearch(query);
                }
                return true;
            }
            return false;
        });
    }

    private void setupClearAllButton() {
        mClearAllButton.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.clear_history_title)
                    .setMessage(R.string.clear_history_message)
                    .setPositiveButton(R.string.clear, (dialog, which) -> {
                        mDbHelper.clearAllHistory();
                        mAdapter.setData(mDbHelper.getRecentSearches(
                                com.example.searchhistory.data.SearchHistoryContract
                                        .SearchHistoryEntry.MAX_HISTORY_ENTRIES));
                        updateEmptyState();
                    })
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
        });
    }

    // ---------------------------------------------------------------
    // Search Logic
    // ---------------------------------------------------------------

    /**
     * Perform a search and cache the query.
     * INTERNET permission is only exercised here — on explicit user action.
     */
    private void performSearch(@NonNull String query) {
        if (TextUtils.isEmpty(query)) return;

        // Hide keyboard after submission
        hideKeyboard();

        // Cache the search query locally (data minimization: query string only)
        mDbHelper.insertOrUpdateSearch(query);

        // Refresh the displayed history
        loadSearchHistory();

        // TODO: Perform actual network search here if needed.
        // The INTERNET permission is declared for this purpose.
        // Example:
        //   SearchApi.fetchResults(query, new SearchCallback() { ... });

        // For now, show feedback that search was cached
        if (BuildConfig.DEBUG_LOG) {
            Log.d(TAG, "Search performed and cached: " + query);
        }

        // Clear input after search
        mSearchInput.setText("");
    }

    // ---------------------------------------------------------------
    // History Display
    // ---------------------------------------------------------------

    private void loadSearchHistory() {
        List<String> recentSearches = mDbHelper.getRecentSearches(
                com.example.searchhistory.data.SearchHistoryContract
                        .SearchHistoryEntry.MAX_HISTORY_ENTRIES);
        mAdapter.setData(recentSearches);
        updateEmptyState();
    }

    private void updateEmptyState() {
        boolean isEmpty = mAdapter.getItemCount() == 0;
        mEmptyStateText.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        mClearAllButton.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
    }

    // ---------------------------------------------------------------
    // Utilities
    // ---------------------------------------------------------------

    private void hideKeyboard() {
        View focused = getCurrentFocus();
        if (focused != null) {
            InputMethodManager imm = (InputMethodManager)
                    getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(focused.getWindowToken(), 0);
            }
        }
    }
}
