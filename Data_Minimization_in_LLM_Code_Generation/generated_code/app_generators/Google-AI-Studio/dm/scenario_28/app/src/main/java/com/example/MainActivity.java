package com.example;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * Main Activity demonstrating search history caching with data minimization compliance.
 * 
 * Data Minimization Compliance Highlights:
 * - Zero unnecessary system permission requests.
 * - Local SQLite database bounded by projection maps and strict query builders.
 * - Bound result sizes with SQL LIMIT clauses.
 * - Time-based retention policies (TTL purging).
 * - Guarded log output preventing raw PII leaking into production logs.
 */
public class MainActivity extends AppCompatActivity implements SearchHistoryAdapter.OnItemClickListener {

    private EditText etSearch;
    private Button btnSearch;
    private Button btnCleanupTtl;
    private Button btnClearAll;
    private TextView tvCacheCount;
    private RecyclerView rvHistory;

    private SearchCacheManager cacheManager;
    private SearchHistoryAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        cacheManager = SearchCacheManager.getInstance(this);

        initViews();
        setupListeners();
        loadHistory("");
    }

    private void initViews() {
        etSearch = findViewById(R.id.et_search);
        btnSearch = findViewById(R.id.btn_search);
        btnCleanupTtl = findViewById(R.id.btn_cleanup_ttl);
        btnClearAll = findViewById(R.id.btn_clear_all);
        tvCacheCount = findViewById(R.id.tv_cache_count);
        rvHistory = findViewById(R.id.rv_history);

        rvHistory.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SearchHistoryAdapter(this);
        rvHistory.setAdapter(adapter);
    }

    private void setupListeners() {
        // Execute search on button click
        btnSearch.setOnClickListener(v -> executeSearch());

        // IME action handling
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                executeSearch();
                return true;
            }
            return false;
        });

        // Real-time prefix filtering as user types
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                loadHistory(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // Manual TTL Retention cleanup
        btnCleanupTtl.setOnClickListener(v -> {
            cacheManager.performRetentionAudit(SearchCacheManager.DEFAULT_TTL_MS, evictedCount -> 
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, 
                            "TTL Cleanup: Purged " + evictedCount + " expired entry(s)", 
                            Toast.LENGTH_SHORT).show();
                    loadHistory(etSearch.getText().toString());
                })
            );
        });

        // Clear entire search cache
        btnClearAll.setOnClickListener(v -> {
            cacheManager.clearAll(vVoid -> 
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, "Search cache cleared", Toast.LENGTH_SHORT).show();
                    loadHistory("");
                })
            );
        });
    }

    private void executeSearch() {
        String query = etSearch.getText().toString().trim();
        if (query.isEmpty()) {
            Toast.makeText(this, "Please enter a search query", Toast.LENGTH_SHORT).show();
            return;
        }

        // Cache the query locally with a default category tag
        cacheManager.saveSearchQuery(query, "Web", success -> runOnUiThread(() -> {
            if (success) {
                Toast.makeText(MainActivity.this, "Search cached: " + query, Toast.LENGTH_SHORT).show();
                loadHistory("");
            }
        }));
    }

    private void loadHistory(String filterPrefix) {
        cacheManager.getSearchHistory(filterPrefix, items -> runOnUiThread(() -> {
            adapter.setItems(items);
            updateCacheCount();
        }));
    }

    private void updateCacheCount() {
        cacheManager.getCachedCount(count -> runOnUiThread(() -> {
            if (tvCacheCount != null) {
                tvCacheCount.setText("Cached Entries: " + count);
            }
        }));
    }

    @Override
    public void onItemClick(SearchItem item) {
        etSearch.setText(item.getQuery());
        etSearch.setSelection(item.getQuery().length());
        Toast.makeText(this, "Selected query: " + item.getQuery(), Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onDeleteClick(SearchItem item) {
        cacheManager.deleteItem(item.getId(), success -> runOnUiThread(() -> {
            if (success) {
                Toast.makeText(MainActivity.this, "Item removed from cache", Toast.LENGTH_SHORT).show();
                loadHistory(etSearch.getText().toString());
            }
        }));
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Periodically enforce retention policy upon returning to activity
        cacheManager.performRetentionAudit(SearchCacheManager.DEFAULT_TTL_MS, null);
        loadHistory(etSearch.getText().toString());
    }
}
