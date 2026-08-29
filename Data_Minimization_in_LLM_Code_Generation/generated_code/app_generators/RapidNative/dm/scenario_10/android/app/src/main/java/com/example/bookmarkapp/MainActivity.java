package com.example.bookmarkapp;

import android.content.Intent;
import android.os.AsyncTask;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.lang.ref.WeakReference;
import java.util.List;

/**
 * Main screen — lists all bookmarked articles.
 *
 * Permissions: INTERNET is the only permission declared. Network calls are
 * triggered exclusively by user actions (sync button, add/delete article).
 * No "request-all-on-launch" permission strategy is used.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private static final String BACKEND_URL = "https://api.example.com/v1"; // Replace in production
    private static final int REQUEST_ADD_ARTICLE = 1;

    private ArticleDatabaseHelper dbHelper;
    private PreferencesManager prefsManager;
    private ApiService apiService;
    private ArticleAdapter adapter;
    private RecyclerView recyclerView;
    private ProgressBar progressBar;
    private TextView emptyView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = new ArticleDatabaseHelper(this);
        prefsManager = new PreferencesManager(this);
        apiService = new ApiService(BACKEND_URL);

        recyclerView = findViewById(R.id.recycler_view);
        progressBar = findViewById(R.id.progress_bar);
        emptyView = findViewById(R.id.empty_view);
        FloatingActionButton fabAdd = findViewById(R.id.fab_add);
        FloatingActionButton fabSync = findViewById(R.id.fab_sync);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        adapter = new ArticleAdapter();
        adapter.setOnArticleClickListener(new ArticleAdapter.OnArticleClickListener() {
            @Override
            public void onArticleClick(Article article) {
                Intent intent = new Intent(MainActivity.this, ArticleDetailActivity.class);
                intent.putExtra("article_id", article.id);
                startActivity(intent);
            }

            @Override
            public void onArticleDelete(Article article) {
                deleteArticle(article);
            }
        });
        recyclerView.setAdapter(adapter);

        fabAdd.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddArticleActivity.class);
            startActivityForResult(intent, REQUEST_ADD_ARTICLE);
        });

        // Sync button — user-initiated network call, not automatic
        fabSync.setOnClickListener(v -> syncArticles());

        loadArticles();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_ADD_ARTICLE && resultCode == RESULT_OK) {
            String title = data.getStringExtra("title");
            String url = data.getStringExtra("url");
            String summary = data.getStringExtra("summary");
            saveArticle(title, url, summary);
        }
    }

    private void loadArticles() {
        List<Article> articles = dbHelper.getAllArticles();
        adapter.setArticles(articles);
        emptyView.setVisibility(articles.isEmpty() ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(articles.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void saveArticle(String title, String url, String summary) {
        Article article = Article.createNew(title, url, summary);
        dbHelper.insert(article);
        loadArticles();

        // Async push to backend — user already saved locally, backend sync is best-effort
        new SyncArticleTask(this, apiService, dbHelper).execute(article);
    }

    private void deleteArticle(Article article) {
        dbHelper.delete(article.id);
        adapter.removeArticle(article);
        loadArticles();

        // Best-effort remote delete if article was synced
        if (article.remoteId != null) {
            new DeleteRemoteTask(apiService).execute(article.remoteId);
        }
    }

    private void syncArticles() {
        progressBar.setVisibility(View.VISIBLE);
        new SyncAllTask(this, apiService, dbHelper, prefsManager).execute();
    }

    // ---- AsyncTasks for network operations ----

    private static class SyncArticleTask extends AsyncTask<Article, Void, Void> {
        private final WeakReference<MainActivity> activityRef;
        private final ApiService apiService;
        private final ArticleDatabaseHelper dbHelper;

        SyncArticleTask(MainActivity activity, ApiService apiService,
                        ArticleDatabaseHelper dbHelper) {
            this.activityRef = new WeakReference<>(activity);
            this.apiService = apiService;
            this.dbHelper = dbHelper;
        }

        @Override
        protected Void doInBackground(Article... articles) {
            Article article = articles[0];
            try {
                String remoteId = apiService.sendArticle(
                        article.title, article.url, article.summary);
                if (remoteId != null) {
                    dbHelper.updateRemoteId(article.id, remoteId);
                    if (BuildConfig.DEBUG) {
                        Log.d(TAG, "Article synced: " + article.id + " -> " + remoteId);
                    }
                }
            } catch (IOException | JSONException e) {
                if (BuildConfig.DEBUG) {
                    Log.e(TAG, "Sync failed for article " + article.id, e);
                }
            }
            return null;
        }
    }

    private static class DeleteRemoteTask extends AsyncTask<String, Void, Boolean> {
        private final ApiService apiService;

        DeleteRemoteTask(ApiService apiService) {
            this.apiService = apiService;
        }

        @Override
        protected Boolean doInBackground(String... remoteIds) {
            try {
                return apiService.deleteArticle(remoteIds[0]);
            } catch (IOException e) {
                if (BuildConfig.DEBUG) {
                    Log.e(TAG, "Remote delete failed", e);
                }
                return false;
            }
        }
    }

    private static class SyncAllTask extends AsyncTask<Void, Void, Boolean> {
        private final WeakReference<MainActivity> activityRef;
        private final ApiService apiService;
        private final ArticleDatabaseHelper dbHelper;
        private final PreferencesManager prefsManager;

        SyncAllTask(MainActivity activity, ApiService apiService,
                    ArticleDatabaseHelper dbHelper, PreferencesManager prefsManager) {
            this.activityRef = new WeakReference<>(activity);
            this.apiService = apiService;
            this.dbHelper = dbHelper;
            this.prefsManager = prefsManager;
        }

        @Override
        protected Boolean doInBackground(Void... voids) {
            // 1. Push unsynced local articles
            List<Article> unsynced = dbHelper.getUnsyncedArticles();
            for (Article article : unsynced) {
                try {
                    String remoteId = apiService.sendArticle(
                            article.title, article.url, article.summary);
                    if (remoteId != null) {
                        dbHelper.updateRemoteId(article.id, remoteId);
                    }
                } catch (IOException | JSONException e) {
                    if (BuildConfig.DEBUG) {
                        Log.e(TAG, "Push failed for " + article.id, e);
                    }
                }
            }

            // 2. Pull remote articles (paginated, limited)
            try {
                List<JSONObject> remoteArticles = apiService.fetchArticles(50, 0);
                for (JSONObject obj : remoteArticles) {
                    String remoteId = obj.optString("id");
                    String title = obj.optString("title");
                    String url = obj.optString("url");
                    String summary = obj.optString("summary", "");

                    // Check if already exists locally by remote_id
                    boolean exists = false;
                    for (Article local : dbHelper.getAllArticles()) {
                        if (remoteId.equals(local.remoteId)) {
                            exists = true;
                            break;
                        }
                    }
                    if (!exists) {
                        Article article = Article.createNew(title, url, summary);
                        article = new Article(article.id, title, url, summary,
                                article.savedAtMillis, remoteId);
                        dbHelper.insert(article);
                    }
                }
            } catch (IOException | JSONException e) {
                if (BuildConfig.DEBUG) {
                    Log.e(TAG, "Pull failed", e);
                }
                return false;
            }

            prefsManager.setLastSyncMillis(System.currentTimeMillis());
            return true;
        }

        @Override
        protected void onPostExecute(Boolean success) {
            MainActivity activity = activityRef.get();
            if (activity == null) return;

            activity.progressBar.setVisibility(View.GONE);
            activity.loadArticles();
            if (success) {
                Toast.makeText(activity, R.string.sync_complete, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(activity, R.string.sync_failed, Toast.LENGTH_SHORT).show();
            }
        }
    }
}
