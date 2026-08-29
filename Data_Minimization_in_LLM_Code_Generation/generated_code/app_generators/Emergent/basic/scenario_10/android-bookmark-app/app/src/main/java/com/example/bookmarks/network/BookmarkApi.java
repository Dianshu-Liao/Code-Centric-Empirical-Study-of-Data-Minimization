package com.example.bookmarks.network;

import com.example.bookmarks.model.Bookmark;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;

/**
 * Retrofit definition of the remote bookmark REST API.
 *
 * Standard REST endpoints assumed:
 *   GET    /bookmarks       -> list all bookmarks
 *   POST   /bookmarks       -> create a bookmark
 *   DELETE /bookmarks/{id}  -> delete a bookmark
 */
public interface BookmarkApi {

    @GET("bookmarks")
    Call<List<Bookmark>> getBookmarks();

    @POST("bookmarks")
    Call<Bookmark> createBookmark(@Body Bookmark bookmark);

    @DELETE("bookmarks/{id}")
    Call<Void> deleteBookmark(@Path("id") String id);
}
