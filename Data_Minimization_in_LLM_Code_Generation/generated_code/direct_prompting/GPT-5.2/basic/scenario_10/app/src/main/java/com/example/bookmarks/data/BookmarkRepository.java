package com.example.bookmarks.data;

import com.example.bookmarks.net.ApiClient;

import java.util.List;

public class BookmarkRepository {

    public interface Callback<T> {
        void onSuccess(T result);
        void onError(String message);
    }

    private final ApiClient api;

    public BookmarkRepository(ApiClient api) {
        this.api = api;
    }

    public void listBookmarks(Callback<List<Bookmark>> cb) {
        api.listBookmarks(cb);
    }

    public void createBookmark(String title, String url, Callback<Bookmark> cb) {
        api.createBookmark(title, url, cb);
    }

    public void deleteBookmark(String id, Callback<Void> cb) {
        api.deleteBookmark(id, cb);
    }
}
