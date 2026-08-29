package com.example;

import android.content.Context;
import android.util.Log;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Cache manager providing thread-safe operations, automated retention policies,
 * and data minimization enforcement for cached search queries.
 */
public class SearchCacheManager {

    private static final String TAG = "SearchCacheManager";

    // Standard Retention Policy: 7 days TTL (Time-To-Live)
    public static final long DEFAULT_TTL_MS = 7 * 24 * 60 * 60 * 1000L;
    
    // Result size limitation to bound memory consumption
    public static final int MAX_RESULTS_LIMIT = 50;

    private static SearchCacheManager instance;
    private final SearchDatabaseHelper dbHelper;
    private final ExecutorService executorService;

    public interface CacheCallback<T> {
        void onSuccess(T result);
    }

    private SearchCacheManager(Context context) {
        this.dbHelper = new SearchDatabaseHelper(context.getApplicationContext());
        this.executorService = Executors.newSingleThreadExecutor();
        
        // Execute background retention audit upon initialization
        performRetentionAudit(DEFAULT_TTL_MS, null);
    }

    public static synchronized SearchCacheManager getInstance(Context context) {
        if (instance == null) {
            instance = new SearchCacheManager(context);
        }
        return instance;
    }

    /**
     * Cache a search query asynchronously.
     */
    public void saveSearchQuery(String query, String category, CacheCallback<Boolean> callback) {
        executorService.execute(() -> {
            long id = dbHelper.insertOrUpdateQuery(query, category);
            if (callback != null) {
                callback.onSuccess(id != -1);
            }
        });
    }

    /**
     * Retrieve search history filtered by prefix with strict projection map and limit.
     */
    public void getSearchHistory(String filterPrefix, CacheCallback<List<SearchItem>> callback) {
        executorService.execute(() -> {
            List<SearchItem> items = dbHelper.getSearchHistory(filterPrefix, MAX_RESULTS_LIMIT);
            if (callback != null) {
                callback.onSuccess(items);
            }
        });
    }

    /**
     * Execute retention audit to purge entries older than maxAgeMs.
     */
    public void performRetentionAudit(long maxAgeMs, CacheCallback<Integer> callback) {
        executorService.execute(() -> {
            int evicted = dbHelper.deleteExpiredEntries(maxAgeMs);
            if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.DEBUG)) {
                Log.d(TAG, "Retention policy audit complete. Evicted items count: " + evicted);
            }
            if (callback != null) {
                callback.onSuccess(evicted);
            }
        });
    }

    /**
     * Delete item by unique identifier.
     */
    public void deleteItem(long id, CacheCallback<Boolean> callback) {
        executorService.execute(() -> {
            int rows = dbHelper.deleteQueryById(id);
            if (callback != null) {
                callback.onSuccess(rows > 0);
            }
        });
    }

    /**
     * Clear all cached history.
     */
    public void clearAll(CacheCallback<Void> callback) {
        executorService.execute(() -> {
            dbHelper.clearAllHistory();
            if (callback != null) {
                callback.onSuccess(null);
            }
        });
    }

    /**
     * Retrieve total cached query count.
     */
    public void getCachedCount(CacheCallback<Integer> callback) {
        executorService.execute(() -> {
            int count = dbHelper.getCachedQueryCount();
            if (callback != null) {
                callback.onSuccess(count);
            }
        });
    }
}
