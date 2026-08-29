package com.example.api;

import com.example.model.Article;
import com.example.model.BookmarkRequest;

import java.util.List;

public interface ApiService {
    interface Callback<T> {
        void onSuccess(T result);
        void onError(String errorMessage);
    }

    void saveBookmark(BookmarkRequest request, Callback<Article> callback);
    void getBookmarks(Callback<List<Article>> callback);
    void deleteBookmark(String articleId, Callback<Boolean> callback);
}
