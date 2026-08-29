package com.example.bookmarks.data;

import androidx.annotation.NonNull;

import com.example.bookmarks.net.BackendClient;

import java.util.List;

public final class BookmarkRepository {

    public interface Callback<T> {
        void onSuccess(T result);
        void onError(@NonNull String message);
    }

    private final BackendClient backendClient;

    public BookmarkRepository(BackendClient backendClient) {
        this.backendClient = backendClient;
    }

    public void saveBookmark(Bookmark bookmark, Callback<Void> cb) {
        // Data minimization: send only fields required for bookmarking (title, url).
        backendClient.saveBookmark(bookmark, cb);
    }

    public void fetchBookmarks(Callback<List<Bookmark>> cb) {
        backendClient.fetchBookmarks(cb);
    }
}
