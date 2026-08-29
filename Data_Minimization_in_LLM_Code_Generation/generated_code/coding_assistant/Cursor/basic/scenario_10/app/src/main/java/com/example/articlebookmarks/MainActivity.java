package com.example.articlebookmarks;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private EditText titleInput;
    private EditText urlInput;
    private ProgressBar progressBar;
    private Button saveButton;
    private ArrayAdapter<String> listAdapter;
    private final List<String> bookmarkDisplayItems = new ArrayList<>();
    private final BookmarkRepository bookmarkRepository = new BookmarkRepository();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTitle("Article Bookmarks");
        setContentView(buildContentView());
        setupEvents();
    }

    private View buildContentView() {
        int padding = (int) (16 * getResources().getDisplayMetrics().density);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(padding, padding, padding, padding);
        root.setLayoutParams(
                new ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                )
        );

        titleInput = new EditText(this);
        titleInput.setHint("Article title");
        root.addView(titleInput, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        urlInput = new EditText(this);
        urlInput.setHint("Article URL");
        root.addView(urlInput, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        saveButton = new Button(this);
        saveButton.setText("Save Bookmark");
        root.addView(saveButton, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        progressBar = new ProgressBar(this);
        progressBar.setVisibility(View.GONE);
        root.addView(progressBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        ListView listView = new ListView(this);
        listAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, bookmarkDisplayItems);
        listView.setAdapter(listAdapter);
        root.addView(listView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
        ));

        return root;
    }

    private void setupEvents() {
        saveButton.setOnClickListener(v -> onSaveClicked());
    }

    private void onSaveClicked() {
        String title = titleInput.getText().toString().trim();
        String url = urlInput.getText().toString().trim();

        if (TextUtils.isEmpty(title) || TextUtils.isEmpty(url)) {
            Toast.makeText(this, "Please enter title and URL", Toast.LENGTH_SHORT).show();
            return;
        }

        Article article = new Article(title, url);
        setLoading(true);
        bookmarkRepository.saveBookmark(article, new BookmarkCallback() {
            @Override
            public void onSuccess(Article savedArticle) {
                runOnUiThread(() -> {
                    setLoading(false);
                    bookmarkDisplayItems.add(0, savedArticle.getTitle() + " - " + savedArticle.getUrl());
                    listAdapter.notifyDataSetChanged();
                    titleInput.setText("");
                    urlInput.setText("");
                    Toast.makeText(MainActivity.this, "Bookmark saved", Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    setLoading(false);
                    Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        saveButton.setEnabled(!loading);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        bookmarkRepository.shutdown();
    }
}
