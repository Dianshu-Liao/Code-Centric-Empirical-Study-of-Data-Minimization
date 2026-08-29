package com.example.apilogger;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;

public final class ApiClient {

    private static volatile ApiClient instance;

    private final OkHttpClient client;

    private ApiClient() {
        client = new OkHttpClient.Builder()
                .addInterceptor(new LoggingInterceptor())
                .build();
    }

    public static ApiClient getInstance() {
        if (instance == null) {
            synchronized (ApiClient.class) {
                if (instance == null) instance = new ApiClient();
            }
        }
        return instance;
    }

    public Call fetchSampleJson(Callback callback) {
        Request request = new Request.Builder()
                .url("https://jsonplaceholder.typicode.com/todos/1")
                .get()
                .build();

        Call call = client.newCall(request);
        call.enqueue(callback);
        return call;
    }
}
