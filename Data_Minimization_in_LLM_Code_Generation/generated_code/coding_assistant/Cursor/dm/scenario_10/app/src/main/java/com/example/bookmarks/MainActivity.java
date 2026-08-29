package com.example.bookmarks;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.bookmarks.data.Bookmark;
import com.example.bookmarks.data.BookmarkRepository;
import com.example.bookmarks.network.BackendApiClient;
import com.example.bookmarks.security.TokenStore;
import com.example.bookmarks.ui.BookmarkAdapter;
import com.example.bookmarks.util.RedactionUtils;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {
    private EditText inputBackend;
    private EditText inputTitle;
    private EditText inputUrl;
    private BookmarkRepository repository;
    private BookmarkAdapter adapter;
    private BackendApiClient apiClient;
    private TokenStore tokenStore;
    private ExecutorService ioExecutor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repository = new BookmarkRepository(this);
        apiClient = new BackendApiClient();
        tokenStore = new TokenStore(this);
        ioExecutor = Executors.newSingleThreadExecutor();

        inputBackend = findViewById(R.id.inputBackend);
        inputTitle = findViewById(R.id.inputTitle);
        inputUrl = findViewById(R.id.inputUrl);
        Button saveButton = findViewById(R.id.buttonSave);
        RecyclerView recyclerView = findViewById(R.id.recyclerView);

        adapter = new BookmarkAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
        refreshList();

        saveButton.setOnClickListener(v -> onSaveClicked());
    }

    private void onSaveClicked() {
        String backendUrl = RedactionUtils.normalizeBackendUrl(inputBackend.getText().toString());
        String title = inputTitle.getText().toString().trim();
        String url = RedactionUtils.sanitizeArticleUrl(inputUrl.getText().toString());
        if (TextUtils.isEmpty(backendUrl) || TextUtils.isEmpty(title) || TextUtils.isEmpty(url)) {
            Toast.makeText(this, "Please fill backend URL, title, and article URL", Toast.LENGTH_SHORT).show();
            return;
        }

        ioExecutor.execute(() -> {
            try {
                long id = repository.saveLocalBookmark(title, url);
                long now = System.currentTimeMillis();
                Bookmark bookmark = new Bookmark(id, title, url, now, now + (30L * 24L * 60L * 60L * 1000L));

                String token = tokenStore.getValidTokenOrNull();
                apiClient.saveBookmark(backendUrl, bookmark, token);

                runOnUiThread(() -> {
                    refreshList();
                    inputTitle.setText("");
                    inputUrl.setText("");
                    Toast.makeText(this, "Bookmark saved", Toast.LENGTH_SHORT).show();
                });
            } catch (Exception ex) {
                runOnUiThread(() -> Toast.makeText(this, "Save failed: " + ex.getMessage(), Toast.LENGTH_LONG).show());
            }
        });
    }

    private void refreshList() {
        ioExecutor.execute(() -> {
            List<Bookmark> latest = repository.loadRecentBookmarks(50);
            runOnUiThread(() -> adapter.replaceItems(latest));
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (ioExecutor != null) {
            ioExecutor.shutdownNow();
        }
    }
}
