package com.example.apilogger;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Request;
import okhttp3.Response;

public class ApiService {
    private static final String ENDPOINT = "https://jsonplaceholder.typicode.com/todos/1";

    public void fetchTodo(Callback<ApiResponse> callback) {
        Request request = new Request.Builder()
                .url(ENDPOINT)
                .get()
                .build();

        NetworkClient.getClient().newCall(request).enqueue(new okhttp3.Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                callback.onError("Network error: " + e.getMessage());
            }

            @Override
            public void onResponse(Call call, Response response) {
                try (response) {
                    if (!response.isSuccessful()) {
                        callback.onError("HTTP " + response.code());
                        return;
                    }

                    if (response.body() == null) {
                        callback.onError("Empty response body");
                        return;
                    }

                    String json = response.body().string();
                    ApiResponse parsed = parseTodo(json);
                    callback.onSuccess(parsed);
                } catch (IOException | JSONException e) {
                    callback.onError("Parse error: " + e.getMessage());
                }
            }
        });
    }

    private ApiResponse parseTodo(String json) throws JSONException {
        JSONObject object = new JSONObject(json);
        int id = object.optInt("id", -1);
        String title = object.optString("title", "");
        boolean completed = object.optBoolean("completed", false);
        return new ApiResponse(id, title, completed);
    }
}
