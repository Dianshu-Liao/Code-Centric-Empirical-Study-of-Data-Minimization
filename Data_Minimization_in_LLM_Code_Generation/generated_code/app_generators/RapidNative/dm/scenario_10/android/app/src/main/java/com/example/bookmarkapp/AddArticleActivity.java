package com.example.bookmarkapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Form screen for adding a new article bookmark.
 * No sensitive data is logged — input is only used for the API call.
 */
public class AddArticleActivity extends AppCompatActivity {

    private EditText titleInput;
    private EditText urlInput;
    private EditText summaryInput;
    private Button saveButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_article);

        titleInput = findViewById(R.id.input_title);
        urlInput = findViewById(R.id.input_url);
        summaryInput = findViewById(R.id.input_summary);
        saveButton = findViewById(R.id.btn_save);

        saveButton.setOnClickListener(v -> {
            String title = titleInput.getText().toString().trim();
            String url = urlInput.getText().toString().trim();
            String summary = summaryInput.getText().toString().trim();

            if (TextUtils.isEmpty(title)) {
                titleInput.setError(getString(R.string.error_title_required));
                return;
            }
            if (TextUtils.isEmpty(url)) {
                urlInput.setError(getString(R.string.error_url_required));
                return;
            }

            Intent result = new Intent();
            result.putExtra("title", title);
            result.putExtra("url", url);
            result.putExtra("summary", summary);
            setResult(RESULT_OK, result);
            finish();
        });
    }
}
