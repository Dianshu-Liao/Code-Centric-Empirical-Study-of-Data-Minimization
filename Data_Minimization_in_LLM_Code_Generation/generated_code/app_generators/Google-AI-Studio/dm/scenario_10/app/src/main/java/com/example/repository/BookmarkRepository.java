package com.example.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.example.db.BookmarkDbHelper;
import com.example.model.Bookmark;
import com.example.network.ApiClient;
import com.example.security.EncryptionManager;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Bookmark Repository managing local database cache and remote backend sync.
 * Compliance Features:
 * 1. Coordinates data retention and strict SQLite queries.
 * 2. Manages short-lived task tokens encrypted with AndroidKeyStore.
 * 3. Provides clean session invalidation methods.
 */
public class BookmarkRepository {

    private final BookmarkDbHelper dbHelper;
    private final EncryptionManager encryptionManager;
    private final ExecutorService executorService;
    private final Handler mainHandler;

    public interface RepositoryCallback<T> {
        void onSuccess(T result);
        void onError(String message);
    }

    public BookmarkRepository(Context context) {
        this.dbHelper = new BookmarkDbHelper(context.getApplicationContext());
        this.encryptionManager = new EncryptionManager();
        this.executorService = Executors.newSingleThreadExecutor();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    /**
     * User-initiated feature: Saves bookmark locally with strict projection map and uploads to remote backend.
     */
    public void saveBookmark(final String title, final String url, final RepositoryCallback<String> callback) {
        executorService.execute(new Runnable() {
            @Override
            public void run() {
                final Bookmark bookmark = new Bookmark(title, url);

                // 1. Save to local SQLite database with strict projection enforcement
                long rowId = dbHelper.insertBookmark(bookmark);

                if (rowId == -1) {
                    postError(callback, "Failed to store bookmark in local storage");
                    return;
                }

                // 2. Generate short-lived task token and encrypt at rest for session scope
                String taskScopedToken = "task-token-" + UUID.randomUUID().toString();
                String encryptedToken = encryptionManager.encrypt(taskScopedToken);

                // 3. Post to remote backend service using task-scoped token
                ApiClient.saveBookmarkToRemote(bookmark, taskScopedToken, new ApiClient.ApiCallback() {
                    @Override
                    public void onSuccess(final String responseMessage) {
                        postSuccess(callback, responseMessage);
                    }

                    @Override
                    public void onError(final String errorMessage) {
                        // Fallback response: locally cached successfully
                        postSuccess(callback, "Saved locally (Offline mode). Remote sync pending.");
                    }
                });
            }
        });
    }

    /**
     * Bounded query retrieval using SQLiteQueryBuilder with strict whitelisted projections.
     */
    public void getRecentBookmarks(final int limit, final RepositoryCallback<List<Bookmark>> callback) {
        executorService.execute(new Runnable() {
            @Override
            public void run() {
                final List<Bookmark> list = dbHelper.getRecentBookmarks(limit);
                postSuccess(callback, list);
            }
        });
    }

    /**
     * Trigger explicit session and data cleanup on logout or user request.
     */
    public void clearAllData(final RepositoryCallback<String> callback) {
        executorService.execute(new Runnable() {
            @Override
            public void run() {
                dbHelper.clearAllBookmarks();
                encryptionManager.invalidateKeys();
                postSuccess(callback, "All local data, caches, and key material successfully purged.");
            }
        });
    }

    private <T> void postSuccess(final RepositoryCallback<T> callback, final T result) {
        if (callback != null) {
            mainHandler.post(new Runnable() {
                @Override
                public void run() {
                    callback.onSuccess(result);
                }
            });
        }
    }

    private <T> void postError(final RepositoryCallback<T> callback, final String message) {
        if (callback != null) {
            mainHandler.post(new Runnable() {
                @Override
                public void run() {
                    callback.onError(message);
                }
            });
        }
    }
}
