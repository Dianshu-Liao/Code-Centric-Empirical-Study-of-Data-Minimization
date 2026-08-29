package com.example.bookmarkapp;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Detail view for a single article.
 * Displays article metadata; opens the URL in the device browser on user tap.
 */
public class ArticleDetailActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_article_detail);

        String articleId = getIntent().getStringExtra("article_id");
        if (articleId == null) {
            finish();
            return;
        }

        ArticleDatabaseHelper dbHelper = new ArticleDatabaseHelper(this);
        Article article = dbHelper.getArticleById(articleId);
        if (article == null) {
            finish();
            return;
        }

        TextView titleView = findViewById(R.id.detail_title);
        TextView urlView = findViewById(R.id.detail_url);
        TextView summaryView = findViewById(R.id.detail_summary);
        TextView dateView = findViewById(R.id.detail_date);
        Button openButton = findViewById(R.id.btn_open_in_browser);

        titleView.setText(article.title);
        urlView.setText(article.url);

        if (article.summary != null && !article.summary.isEmpty()) {
            summaryView.setText(article.summary);
        } else {
            summaryView.setText(R.string.no_summary);
        }

        SimpleDateFormat sdf = new SimpleDateFormat("MMMM d, yyyy 'at' h:mm a", Locale.getDefault());
        dateView.setText(sdf.format(new Date(article.savedAtMillis)));

        // User-initiated browser intent — no data transmitted by the app
        openButton.setOnClickListener(v -> {
            Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(article.url));
            startActivity(browserIntent);
        });
    }
}
