package com.example.searchcache;

import android.os.Bundle;
import android.util.Log;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.searchcache.crypto.CryptoManager;
import com.example.searchcache.data.RetentionManager;
import com.example.searchcache.data.SearchHistoryDao;
import com.example.searchcache.data.SearchHistoryDbHelper;
import com.example.searchcache.data.SearchHistoryEntry;
import com.example.searchcache.ui.SearchHistoryAdapter;

import java.util.List;

/**
 * Single-screen search experience backed by an encrypted, self-expiring local
 * history cache.
 *
 * Data-minimization behaviour in this Activity:
 *   - No permissions are requested here (or anywhere): the app needs none.
 *     There is NO "request-all-on-launch" strategy and no permission calls in
 *     lifecycle/launcher context. Every data-writing action is tied to an
 *     explicit user gesture (Search button / IME action).
 *   - Logs are guarded by BuildConfig.DEBUG and never contain raw search terms,
 *     credentials or device identifiers.
 *   - onResume() only enforces the retention policy (deletes expired rows); it
 *     never collects new data on its own.
 */
public final class MainActivity extends AppCompatActivity
        implements SearchHistoryAdapter.Listener {

    private static final String TAG = "SearchHistory";
    private static final int MAX_VISIBLE_HISTORY = 50;

    private EditText searchInput;
    private TextView emptyView;
    private SearchHistoryAdapter adapter;

    private SearchHistoryDao dao;
    private RetentionManager retentionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        try {
            CryptoManager cryptoManager = new CryptoManager();
            SearchHistoryDbHelper dbHelper = new SearchHistoryDbHelper(getApplicationContext());
            dao = new SearchHistoryDao(dbHelper, cryptoManager);
            retentionManager = new RetentionManager(dao, cryptoManager);
        } catch (CryptoManager.CryptoException e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to initialize secure storage", e);
            }
            Toast.makeText(this, "Secure storage unavailable", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        bindViews();
    }

    private void bindViews() {
        searchInput = findViewById(R.id.searchInput);
        emptyView = findViewById(R.id.emptyView);
        Button searchButton = findViewById(R.id.searchButton);
        Button clearHistoryButton = findViewById(R.id.clearHistoryButton);
        RecyclerView recyclerView = findViewById(R.id.historyRecyclerView);

        adapter = new SearchHistoryAdapter(this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        // User-initiated: tapping the Search button.
        searchButton.setOnClickListener(v -> performSearch());

        // User-initiated: keyboard "search" action.
        searchInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch();
                return true;
            }
            return false;
        });

        // User-initiated: clearing all history triggers a full retention purge.
        clearHistoryButton.setOnClickListener(v -> clearHistory());
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Enforce time-based retention every time the screen becomes visible.
        // This only DELETES expired data - it never gathers anything new.
        int purged = retentionManager.enforceExpiry();
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Retention sweep removed " + purged + " expired entries");
        }
        refreshHistory();
    }

    private void performSearch() {
        String query = searchInput.getText().toString().trim();
        if (query.isEmpty()) {
            return;
        }
        try {
            // Only the search term itself is stored - no timestamps of use,
            // no device ids, no unrelated attributes are bundled in.
            dao.insertOrRefresh(query);
        } catch (CryptoManager.CryptoException e) {
            if (BuildConfig.DEBUG) {
                // Note: the raw query is intentionally NOT logged.
                Log.e(TAG, "Unable to cache search term", e);
            }
            Toast.makeText(this, "Could not save search", Toast.LENGTH_SHORT).show();
        }
        searchInput.setText("");
        refreshHistory();
    }

    private void clearHistory() {
        try {
            retentionManager.purgeAll();
            Toast.makeText(this, R.string.history_cleared, Toast.LENGTH_SHORT).show();
        } catch (CryptoManager.CryptoException e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to purge history", e);
            }
        }
        refreshHistory();
    }

    private void refreshHistory() {
        try {
            List<SearchHistoryEntry> entries =
                    dao.getRecentSearches(retentionManager.currentCutoff(), MAX_VISIBLE_HISTORY);
            adapter.submit(entries);
            emptyView.setVisibility(entries.isEmpty() ? TextView.VISIBLE : TextView.GONE);
        } catch (CryptoManager.CryptoException e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Unable to load history", e);
            }
        }
    }

    @Override
    public void onItemClicked(SearchHistoryEntry entry) {
        // Reuse a previous term - a core cache convenience feature.
        searchInput.setText(entry.term);
        searchInput.setSelection(entry.term.length());
    }

    @Override
    public void onItemDeleted(SearchHistoryEntry entry) {
        dao.deleteById(entry.id);
        refreshHistory();
    }
}
