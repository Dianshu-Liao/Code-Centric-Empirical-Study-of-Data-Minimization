package com.example;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.api.ApiClient;
import com.example.api.ApiService;
import com.example.model.Article;
import com.example.model.BookmarkRequest;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private EditText etTitle;
    private EditText etUrl;
    private EditText etDescription;
    private Spinner spinnerCategory;
    private Button btnSave;
    private RecyclerView recyclerView;

    private ArticleAdapter adapter;
    private ApiService apiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Dynamic Layout construction for complete UI without XML dependencies
        android.widget.LinearLayout rootLayout = new android.widget.LinearLayout(this);
        rootLayout.setOrientation(android.widget.LinearLayout.VERTICAL);
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        rootLayout.setPadding(padding, padding, padding, padding);

        etTitle = new EditText(this);
        etTitle.setHint("Article Title");

        etUrl = new EditText(this);
        etUrl.setHint("Article URL (e.g. https://...)");
        etUrl.setInputType(android.text.InputType.TYPE_TEXT_VARIATION_URI);

        etDescription = new EditText(this);
        etDescription.setHint("Description (Optional)");

        spinnerCategory = new Spinner(this);
        String[] categories = {"Tech", "News", "Tutorial", "Documentation", "General"};
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, categories);
        spinnerCategory.setAdapter(spinnerAdapter);

        btnSave = new Button(this);
        btnSave.setText("Save Bookmark to Backend");

        recyclerView = new RecyclerView(this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        rootLayout.addView(etTitle);
        rootLayout.addView(etUrl);
        rootLayout.addView(etDescription);
        rootLayout.addView(spinnerCategory);
        rootLayout.addView(btnSave);
        rootLayout.addView(recyclerView);

        setContentView(rootLayout);

        apiService = new ApiClient();

        adapter = new ArticleAdapter(new ArticleAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(Article article) {
                try {
                    Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(article.getUrl()));
                    startActivity(intent);
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "Cannot open URL", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onDeleteClick(Article article) {
                deleteBookmark(article);
            }
        });
        recyclerView.setAdapter(adapter);

        btnSave.setOnClickListener(v -> saveBookmark());

        loadBookmarks();
    }

    private void saveBookmark() {
        String title = etTitle.getText().toString().trim();
        String url = etUrl.getText().toString().trim();
        String description = etDescription.getText().toString().trim();
        String category = spinnerCategory.getSelectedItem().toString();

        if (TextUtils.isEmpty(title) || TextUtils.isEmpty(url)) {
            Toast.makeText(this, "Please enter title and URL", Toast.LENGTH_SHORT).show();
            return;
        }

        BookmarkRequest request = new BookmarkRequest(title, url, description, category);
        btnSave.setEnabled(false);

        apiService.saveBookmark(request, new ApiService.Callback<Article>() {
            @Override
            public void onSuccess(Article result) {
                btnSave.setEnabled(true);
                Toast.makeText(MainActivity.this, "Saved to remote backend!", Toast.LENGTH_SHORT).show();
                etTitle.setText("");
                etUrl.setText("");
                etDescription.setText("");
                loadBookmarks();
            }

            @Override
            public void onError(String errorMessage) {
                btnSave.setEnabled(true);
                Toast.makeText(MainActivity.this, "Error: " + errorMessage, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadBookmarks() {
        apiService.getBookmarks(new ApiService.Callback<List<Article>>() {
            @Override
            public void onSuccess(List<Article> result) {
                adapter.setArticles(result);
            }

            @Override
            public void onError(String errorMessage) {
                Toast.makeText(MainActivity.this, "Failed to load bookmarks", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void deleteBookmark(Article article) {
        apiService.deleteBookmark(article.getId(), new ApiService.Callback<Boolean>() {
            @Override
            public void onSuccess(Boolean result) {
                Toast.makeText(MainActivity.this, "Bookmark deleted", Toast.LENGTH_SHORT).show();
                loadBookmarks();
            }

            @Override
            public void onError(String errorMessage) {
                Toast.makeText(MainActivity.this, "Failed to delete bookmark", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
