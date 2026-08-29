package com.bookmarker.app;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;

public interface ApiService {

    @GET("articles")
    Call<List<Article>> getArticles();

    @GET("articles/{id}")
    Call<Article> getArticle(@Path("id") String id);

    @POST("articles")
    Call<Article> createArticle(@Body Article article);

    @PUT("articles/{id}")
    Call<Article> updateArticle(@Path("id") String id, @Body Article article);

    @DELETE("articles/{id}")
    Call<Void> deleteArticle(@Path("id") String id);
}
