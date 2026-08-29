package com.bookmarker.app;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;

public class AddEditArticleActivity extends AppCompatActivity {

    private TextInputEditText editTitle, editUrl, editDescription, editTags;
    private MaterialButton buttonSave, buttonDelete;
    private ArticleRepository repository;
    private boolean isEditing = false;
    private String editingId = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_article);

        repository = new ArticleRepository(this);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        editTitle = findViewById(R.id.edit_title);
        editUrl = findViewById(R.id.edit_url);
        editDescription = findViewById(R.id.edit_description);
        editTags = findViewById(R.id.edit_tags);
        buttonSave = findViewById(R.id.button_save);
        buttonDelete = findViewById(R.id.button_delete);

        // Check if we are editing
        String articleId = getIntent().getStringExtra("article_id");
        if (articleId != null) {
            isEditing = true;
            editingId = articleId;
            toolbar.setTitle(R.string.edit_article);
            buttonDelete.setVisibility(View.VISIBLE);
            loadArticle(articleId);
        } else {
            toolbar.setTitle(R.string.add_article);
        }

        buttonSave.setOnClickListener(v -> saveArticle());

        buttonDelete.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.delete)
                    .setMessage(R.string.confirm_delete)
                    .setPositiveButton(R.string.yes, (dialog, which) -> deleteArticle())
                    .setNegativeButton(R.string.no, null)
                    .show();
        });
    }

    private void loadArticle(String id) {
        repository.getArticleById(id, new ArticleRepository.SingleArticleCallback() {
            @Override
            public void onSuccess(Article article) {
                editTitle.setText(article.getTitle());
                editUrl.setText(article.getUrl());
                editDescription.setText(article.getDescription());
                editTags.setText(article.getTags());
            }

            @Override
            public void onError(String message) {
                Toast.makeText(AddEditArticleActivity.this,
                        message, Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void saveArticle() {
        String title = editTitle.getText() != null
                ? editTitle.getText().toString().trim() : "";
        String url = editUrl.getText() != null
                ? editUrl.getText().toString().trim() : "";
        String description = editDescription.getText() != null
                ? editDescription.getText().toString().trim() : "";
        String tags = editTags.getText() != null
                ? editTags.getText().toString().trim() : "";

        if (title.isEmpty()) {
            editTitle.setError("Title is required");
            return;
        }
        if (url.isEmpty()) {
            editUrl.setError("URL is required");
            return;
        }

        buttonSave.setEnabled(false);
        buttonSave.setText(R.string.saving);

        String now = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'",
                Locale.US).format(new Date());

        if (isEditing && editingId != null) {
            Article article = new Article(editingId, title, url, description,
                    tags, null, now);
            repository.updateArticle(editingId, article, new ArticleRepository.SingleArticleCallback() {
                @Override
                public void onSuccess(Article article) {
                    setResult(RESULT_OK);
                    finish();
                }

                @Override
                public void onError(String message) {
                    buttonSave.setEnabled(true);
                    buttonSave.setText(R.string.save);
                    Toast.makeText(AddEditArticleActivity.this,
                            message, Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            String id = UUID.randomUUID().toString();
            Article article = new Article(id, title, url, description,
                    tags, now, now);
            repository.createArticle(article, new ArticleRepository.SingleArticleCallback() {
                @Override
                public void onSuccess(Article article) {
                    setResult(RESULT_OK);
                    finish();
                }

                @Override
                public void onError(String message) {
                    buttonSave.setEnabled(true);
                    buttonSave.setText(R.string.save);
                    Toast.makeText(AddEditArticleActivity.this,
                            message, Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    private void deleteArticle() {
        if (editingId == null) return;

        buttonDelete.setEnabled(false);
        buttonDelete.setText(R.string.deleting);

        repository.deleteArticle(editingId, new ArticleRepository.VoidCallback() {
            @Override
            public void onSuccess() {
                setResult(RESULT_OK);
                finish();
            }

            @Override
            public void onError(String message) {
                buttonDelete.setEnabled(true);
                buttonDelete.setText(R.string.delete);
                Toast.makeText(AddEditArticleActivity.this,
                        message, Toast.LENGTH_SHORT).show();
            }
        });
    }
}
