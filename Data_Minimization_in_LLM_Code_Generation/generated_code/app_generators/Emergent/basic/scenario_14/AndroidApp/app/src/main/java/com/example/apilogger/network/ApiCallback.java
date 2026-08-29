package com.example.apilogger.network;

import java.util.List;

import com.example.apilogger.model.Post;

/**
 * Callback interface used to deliver network results back to the caller.
 * Results are always delivered on the Android main (UI) thread.
 */
public interface ApiCallback {

    void onSuccess(List<Post> posts);

    void onError(String message);
}
