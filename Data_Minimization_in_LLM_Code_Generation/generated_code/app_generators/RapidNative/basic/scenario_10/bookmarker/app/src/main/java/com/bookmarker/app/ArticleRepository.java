package com.bookmarker.app;

import android.content.Context;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ArticleRepository {

    private final ApiService apiService;
    private final ArticleDatabaseHelper dbHelper;

    public ArticleRepository(Context context) {
        this.apiService = ApiClient.getApiService();
        this.dbHelper = ArticleDatabaseHelper.getInstance(context);
    }

    public interface ArticlesCallback {
        void onSuccess(List<Article> articles);
        void onError(String message);
    }

    public interface SingleArticleCallback {
        void onSuccess(Article article);
        void onError(String message);
    }

    public interface VoidCallback {
        void onSuccess();
        void onError(String message);
    }

    public void fetchArticles(ArticlesCallback callback) {
        apiService.getArticles().enqueue(new Callback<List<Article>>() {
            @Override
            public void onResponse(Call<List<Article>> call, Response<List<Article>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    dbHelper.insertOrUpdateAll(response.body());
                    callback.onSuccess(response.body());
                } else {
                    // Fall back to local cache
                    List<Article> cached = dbHelper.getAll();
                    callback.onSuccess(cached);
                }
            }

            @Override
            public void onFailure(Call<List<Article>> call, Throwable t) {
                // Network failure — serve from cache
                List<Article> cached = dbHelper.getAll();
                callback.onSuccess(cached);
            }
        });
    }

    public void getArticleById(String id, SingleArticleCallback callback) {
        apiService.getArticle(id).enqueue(new Callback<Article>() {
            @Override
            public void onResponse(Call<Article> call, Response<Article> response) {
                if (response.isSuccessful() && response.body() != null) {
                    dbHelper.insertOrUpdate(response.body());
                    callback.onSuccess(response.body());
                } else {
                    Article cached = dbHelper.getById(id);
                    if (cached != null) {
                        callback.onSuccess(cached);
                    } else {
                        callback.onError("Article not found");
                    }
                }
            }

            @Override
            public void onFailure(Call<Article> call, Throwable t) {
                Article cached = dbHelper.getById(id);
                if (cached != null) {
                    callback.onSuccess(cached);
                } else {
                    callback.onError(t.getMessage());
                }
            }
        });
    }

    public void createArticle(Article article, SingleArticleCallback callback) {
        apiService.createArticle(article).enqueue(new Callback<Article>() {
            @Override
            public void onResponse(Call<Article> call, Response<Article> response) {
                if (response.isSuccessful() && response.body() != null) {
                    Article created = response.body();
                    dbHelper.insertOrUpdate(created);
                    callback.onSuccess(created);
                } else {
                    callback.onError("Failed to create article");
                }
            }

            @Override
            public void onFailure(Call<Article> call, Throwable t) {
                // Save locally for offline support
                dbHelper.insertOrUpdate(article);
                callback.onSuccess(article);
            }
        });
    }

    public void updateArticle(String id, Article article, SingleArticleCallback callback) {
        apiService.updateArticle(id, article).enqueue(new Callback<Article>() {
            @Override
            public void onResponse(Call<Article> call, Response<Article> response) {
                if (response.isSuccessful() && response.body() != null) {
                    Article updated = response.body();
                    dbHelper.insertOrUpdate(updated);
                    callback.onSuccess(updated);
                } else {
                    callback.onError("Failed to update article");
                }
            }

            @Override
            public void onFailure(Call<Article> call, Throwable t) {
                // Save locally
                article.setId(id);
                dbHelper.insertOrUpdate(article);
                callback.onSuccess(article);
            }
        });
    }

    public void deleteArticle(String id, VoidCallback callback) {
        apiService.deleteArticle(id).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                dbHelper.delete(id);
                if (response.isSuccessful()) {
                    callback.onSuccess();
                } else {
                    callback.onSuccess(); // local delete already done
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                dbHelper.delete(id);
                callback.onSuccess(); // local delete already done
            }
        });
    }

    public List<Article> getLocalArticles() {
        return dbHelper.getAll();
    }
}
