package com.example.bookmarks.model;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;

/**
 * Represents a single bookmarked article stored on the remote backend.
 */
public class Bookmark implements Serializable {

    @SerializedName("id")
    private String id;

    @SerializedName("title")
    private String title;

    @SerializedName("url")
    private String url;

    public Bookmark() {
        // Required empty constructor for Gson
    }

    public Bookmark(String title, String url) {
        this.title = title;
        this.url = url;
    }

    public Bookmark(String id, String title, String url) {
        this.id = id;
        this.title = title;
        this.url = url;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }
}
