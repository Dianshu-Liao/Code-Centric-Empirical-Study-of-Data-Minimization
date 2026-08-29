package com.example.articlebookmarks;

public interface BookmarkCallback {
    void onSuccess(Article savedArticle);
    void onError(String message);
}
