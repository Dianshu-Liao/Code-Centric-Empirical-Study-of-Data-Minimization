package com.example.bookmarks.data;

import com.example.bookmarks.model.Bookmark;
import com.example.bookmarks.net.ApiClient;
import com.example.bookmarks.util.SecureLog;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Mediates between the remote backend (source of truth) and the encrypted
 * local cache. All network work runs off the main thread.
 */
public final class BookmarkRepository {

    public interface Callback<T> {
        void onResult(T value);
        void onError(Exception e);
    }

    private final ApiClient api = new ApiClient();
    private final BookmarkDbHelper db;
    private final ExecutorService io = Executors.newSingleThreadExecutor();

    public BookmarkRepository(BookmarkDbHelper db) {
        this.db = db;
    }

    /** Returns cached bookmarks immediately from the encrypted local store. */
    public void loadCached(Callback<List<Bookmark>> cb) {
        io.execute(() -> {
            try {
                cb.onResult(db.queryActive());
            } catch (Exception e) {
                cb.onError(e);
            }
        });
    }

    /** Pulls the latest list from the backend and refreshes the local cache. */
    public void sync(Callback<List<Bookmark>> cb) {
        io.execute(() -> {
            try {
                List<Bookmark> remote = api.list();
                for (Bookmark b : remote) {
                    db.upsert(b);
                }
                cb.onResult(db.queryActive());
            } catch (Exception e) {
                SecureLog.e("sync failed", e);
                cb.onError(e);
            }
        });
    }

    /** Saves a bookmark remotely, then caches it locally. */
    public void save(String title, String url, String note, Callback<Bookmark> cb) {
        io.execute(() -> {
            try {
                Bookmark saved = api.create(title, url, note);
                db.upsert(saved);
                cb.onResult(saved);
            } catch (Exception e) {
                SecureLog.e("save failed", e);
                cb.onError(e);
            }
        });
    }
}
