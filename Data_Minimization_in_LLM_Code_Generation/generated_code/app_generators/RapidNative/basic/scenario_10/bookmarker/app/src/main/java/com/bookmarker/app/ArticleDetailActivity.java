package com.bookmarker.app;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.button.MaterialButton;

public class ArticleDetailActivity extends AppCompatActivity {

    private TextView textTitle, textDate, textTags, textUrl, textDescription;
    private MaterialButton buttonOpenUrl, buttonEdit;
    private ArticleRepository repository;
    private Article currentArticle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_article_detail);

        repository = new ArticleRepository(this);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        textTitle = findViewById(R.id.text_detail_title);
        textDate = findViewById(R.id.text_detail_date);
        textTags = findViewById(R.id.text_detail_tags);
        textUrl = findViewById(R.id.text_detail_url);
        textDescription = findViewById(R.id.text_detail_description);
        buttonOpenUrl = findViewById(R.id.button_open_url);
        buttonEdit = findViewById(R.id.button_edit);

        String articleId = getIntent().getStringExtra("article_id");
        if (articleId != null) {
            loadArticle(articleId);
        } else {
            Toast.makeText(this, R.string.article_not_found, Toast.LENGTH_SHORT).show();
            finish();
        }

        buttonOpenUrl.setOnClickListener(v -> {
            if (currentArticle != null && currentArticle.getUrl() != null
                    && !currentArticle.getUrl().isEmpty()) {
                Intent browserIntent = new Intent(Intent.ACTION_VIEW,
                        Uri.parse(currentArticle.getUrl()));
                startActivity(browserIntent);
            }
        });

        buttonEdit.setOnClickListener(v -> {
            if (currentArticle != null) {
                Intent intent = new Intent(ArticleDetailActivity.this,
                        AddEditArticleActivity.class);
                intent.putExtra("article_id", currentArticle.getId());
                startActivityForResult(intent, 101);
            }
        });
    }

    private void loadArticle(String id) {
        repository.getArticleById(id, new ArticleRepository.SingleArticleCallback() {
            @Override
            public void onSuccess(Article article) {
                currentArticle = article;
                displayArticle(article);
            }

            @Override
            public void onError(String message) {
                Toast.makeText(ArticleDetailActivity.this,
                        message, Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void displayArticle(Article article) {
        textTitle.setText(article.getTitle());
        textUrl.setText(article.getUrl());

        String date = article.getCreatedAt();
        textDate.setText(date != null ? "Saved: " + date : "");

        String tags = article.getTags();
        if (tags != null && !tags.isEmpty()) {
            textTags.setText("🏷 " + tags);
            textTags.setVisibility(View.VISIBLE);
        } else {
            textTags.setVisibility(View.GONE);
        }

        String description = article.getDescription();
        if (description != null && !description.isEmpty()) {
            textDescription.setText(description);
            textDescription.setVisibility(View.VISIBLE);
        } else {
            textDescription.setVisibility(View.GONE);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK && currentArticle != null) {
            loadArticle(currentArticle.getId());
        }
    }
}
