package com.example.bookmarks;

import android.app.Application;

import com.example.bookmarks.data.BookmarkRepository;
import com.example.bookmarks.security.TokenStore;

public class BookmarkApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        new BookmarkRepository(this).purgeExpired();
        new TokenStore(this).getValidTokenOrNull();
    }
}
