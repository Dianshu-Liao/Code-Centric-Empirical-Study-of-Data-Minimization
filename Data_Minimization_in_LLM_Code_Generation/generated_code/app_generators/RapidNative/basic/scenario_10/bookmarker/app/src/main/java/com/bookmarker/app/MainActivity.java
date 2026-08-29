package com.bookmarker.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final int REQUEST_ADD_ARTICLE = 100;
    private static final int REQUEST_VIEW_ARTICLE = 101;

    private RecyclerView recyclerView;
    private ArticleAdapter adapter;
    private ArticleRepository repository;
    private TextView textEmpty;
    private SwipeRefreshLayout swipeRefresh;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repository = new ArticleRepository(this);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        textEmpty = findViewById(R.id.text_empty);
        recyclerView = findViewById(R.id.recycler_articles);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        adapter = new ArticleAdapter();
        recyclerView.setAdapter(adapter);

        adapter.setOnArticleClickListener(article -> {
            Intent intent = new Intent(MainActivity.this, ArticleDetailActivity.class);
            intent.putExtra("article_id", article.getId());
            startActivityForResult(intent, REQUEST_VIEW_ARTICLE);
        });

        adapter.setOnArticleDeleteListener((article, position) -> {
            new AlertDialog.Builder(MainActivity.this)
                    .setTitle(R.string.delete)
                    .setMessage(R.string.confirm_delete)
                    .setPositiveButton(R.string.yes, (dialog, which) -> {
                        repository.deleteArticle(article.getId(), new ArticleRepository.VoidCallback() {
                            @Override
                            public void onSuccess() {
                                adapter.removeArticle(position);
                                updateEmptyView();
                                Toast.makeText(MainActivity.this,
                                        "Article deleted", Toast.LENGTH_SHORT).show();
                            }

                            @Override
                            public void onError(String message) {
                                adapter.removeArticle(position);
                                updateEmptyView();
                                Toast.makeText(MainActivity.this,
                                        message, Toast.LENGTH_SHORT).show();
                            }
                        });
                    })
                    .setNegativeButton(R.string.no, null)
                    .show();
        });

        FloatingActionButton fab = findViewById(R.id.fab_add);
        fab.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddEditArticleActivity.class);
            startActivityForResult(intent, REQUEST_ADD_ARTICLE);
        });

        swipeRefresh = findViewById(R.id.swipe_refresh);
        swipeRefresh.setOnRefreshListener(this::loadArticles);

        loadArticles();
    }

    private void loadArticles() {
        swipeRefresh.setRefreshing(true);
        repository.fetchArticles(new ArticleRepository.ArticlesCallback() {
            @Override
            public void onSuccess(List<Article> articles) {
                swipeRefresh.setRefreshing(false);
                adapter.setArticles(articles);
                updateEmptyView();
            }

            @Override
            public void onError(String message) {
                swipeRefresh.setRefreshing(false);
                // Fall back to local cache
                List<Article> localArticles = repository.getLocalArticles();
                adapter.setArticles(localArticles);
                updateEmptyView();
                if (!message.isEmpty()) {
                    Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void updateEmptyView() {
        if (adapter.getItemCount() == 0) {
            textEmpty.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            textEmpty.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK) {
            loadArticles();
        }
    }
}
