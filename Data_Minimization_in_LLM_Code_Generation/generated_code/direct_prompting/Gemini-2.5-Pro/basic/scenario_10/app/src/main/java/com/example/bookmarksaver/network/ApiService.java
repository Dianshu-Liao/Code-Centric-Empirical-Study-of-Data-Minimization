package com.example.bookmarksaver.network;

import com.example.bookmarksaver.model.Article;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

public interface ApiService {

    /**
     * Sends an article to be saved on the server.
     * We are using a mock endpoint that simulates creating a new post.
     */
    @POST("posts")
    Call<Article> saveArticle(@Body Article article);

}
