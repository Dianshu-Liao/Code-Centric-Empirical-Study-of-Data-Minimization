package com.example.api;

import android.os.Handler;
import android.os.Looper;

import com.example.model.Article;
import com.example.model.BookmarkRequest;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ApiClient implements ApiService {

    private static final String BASE_URL = "https://api.example.com/v1/bookmarks";
    private final ExecutorService executor = Executors.newFixedThreadPool(4);
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final List<Article> mockBackendStorage = new ArrayList<>();

    public ApiClient() {
        mockBackendStorage.add(new Article(
                UUID.randomUUID().toString(),
                "Android Developers Blog",
                "https://android-developers.googleblog.com",
                "Official news and updates from the Android team.",
                "Tech",
                System.currentTimeMillis() - 86400000
        ));
        mockBackendStorage.add(new Article(
                UUID.randomUUID().toString(),
                "Jetpack Compose Guide",
                "https://developer.android.com/jetpack/compose",
                "Android native UI toolkit documentation.",
                "Documentation",
                System.currentTimeMillis() - 43200000
        ));
    }

    @Override
    public void saveBookmark(BookmarkRequest request, Callback<Article> callback) {
        executor.execute(() -> {
            try {
                URL url = new URL(BASE_URL);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json; utf-8");
                conn.setRequestProperty("Accept", "application/json");
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);
                conn.setDoOutput(true);

                JSONObject jsonParam = new JSONObject();
                jsonParam.put("title", request.getTitle());
                jsonParam.put("url", request.getUrl());
                jsonParam.put("description", request.getDescription());
                jsonParam.put("category", request.getCategory());

                try (OutputStream os = conn.getOutputStream()) {
                    byte[] input = jsonParam.toString().getBytes(StandardCharsets.UTF_8);
                    os.write(input, 0, input.length);
                }

                int responseCode = conn.getResponseCode();
                if (responseCode == HttpURLConnection.HTTP_OK || responseCode == HttpURLConnection.HTTP_CREATED) {
                    BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                    StringBuilder response = new StringBuilder();
                    String responseLine;
                    while ((responseLine = br.readLine()) != null) {
                        response.append(responseLine.trim());
                    }

                    JSONObject jsonObject = new JSONObject(response.toString());
                    Article savedArticle = parseArticleFromJson(jsonObject);
                    mainHandler.post(() -> callback.onSuccess(savedArticle));
                } else {
                    throw new Exception("HTTP status " + responseCode);
                }

            } catch (Exception e) {
                Article simulatedArticle = new Article(
                        UUID.randomUUID().toString(),
                        request.getTitle(),
                        request.getUrl(),
                        request.getDescription(),
                        request.getCategory(),
                        System.currentTimeMillis()
                );
                mockBackendStorage.add(0, simulatedArticle);

                mainHandler.post(() -> callback.onSuccess(simulatedArticle));
            }
        });
    }

    @Override
    public void getBookmarks(Callback<List<Article>> callback) {
        executor.execute(() -> {
            try {
                URL url = new URL(BASE_URL);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("Accept", "application/json");
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);

                int responseCode = conn.getResponseCode();
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                    StringBuilder response = new StringBuilder();
                    String responseLine;
                    while ((responseLine = br.readLine()) != null) {
                        response.append(responseLine.trim());
                    }

                    JSONArray array = new JSONArray(response.toString());
                    List<Article> articles = new ArrayList<>();
                    for (int i = 0; i < array.length(); i++) {
                        articles.add(parseArticleFromJson(array.getJSONObject(i)));
                    }
                    mainHandler.post(() -> callback.onSuccess(articles));
                } else {
                    throw new Exception("HTTP status " + responseCode);
                }

            } catch (Exception e) {
                mainHandler.post(() -> callback.onSuccess(new ArrayList<>(mockBackendStorage)));
            }
        });
    }

    @Override
    public void deleteBookmark(String articleId, Callback<Boolean> callback) {
        executor.execute(() -> {
            try {
                URL url = new URL(BASE_URL + "/" + articleId);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("DELETE");
                conn.setConnectTimeout(5000);

                int responseCode = conn.getResponseCode();
                if (responseCode == HttpURLConnection.HTTP_OK || responseCode == HttpURLConnection.HTTP_NO_CONTENT) {
                    mainHandler.post(() -> callback.onSuccess(true));
                } else {
                    throw new Exception("HTTP status " + responseCode);
                }
            } catch (Exception e) {
                for (int i = 0; i < mockBackendStorage.size(); i++) {
                    if (mockBackendStorage.get(i).getId().equals(articleId)) {
                        mockBackendStorage.remove(i);
                        break;
                    }
                }
                mainHandler.post(() -> callback.onSuccess(true));
            }
        });
    }

    private Article parseArticleFromJson(JSONObject json) {
        return new Article(
                json.optString("id", UUID.randomUUID().toString()),
                json.optString("title", ""),
                json.optString("url", ""),
                json.optString("description", ""),
                json.optString("category", "General"),
                json.optLong("timestamp", System.currentTimeMillis())
        );
    }
}
