package com.example.scenario14.network;

import androidx.annotation.NonNull;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class ApiClient {

    private static final String API_URL = "https://jsonplaceholder.typicode.com/posts/1";

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .addInterceptor(new NetworkLogger())
            .build();

    public interface ApiCallback {
        void onSuccess(@NonNull String body);

        void onFailure(@NonNull IOException exception);
    }

    public void fetchPost(@NonNull ApiCallback callback) {
        Request request = new Request.Builder()
                .url(API_URL)
                .get()
                .build();

        client.newCall(request).enqueue(new okhttp3.Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                callback.onFailure(e);
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) {
                try (Response responseSafe = response) {
                    if (!responseSafe.isSuccessful()) {
                        callback.onFailure(new IOException("Unexpected HTTP " + responseSafe.code()));
                        return;
                    }
                    String body = responseSafe.body() != null ? responseSafe.body().string() : "";
                    callback.onSuccess(body);
                } catch (IOException e) {
                    callback.onFailure(e);
                }
            }
        });
    }
}
