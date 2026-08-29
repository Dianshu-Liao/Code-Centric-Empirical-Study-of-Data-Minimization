package com.example.bookmarksaver;

import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.bookmarksaver.databinding.ActivityMainBinding;
import com.example.bookmarksaver.model.Article;
import com.example.bookmarksaver.network.ApiService;
import com.example.bookmarksaver.network.RetrofitClient;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private ApiService apiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        apiService = RetrofitClient.getApiService();

        binding.saveButton.setOnClickListener(v -> {
            if (validateInput()) {
                saveBookmark();
            }
        });
    }

    private boolean validateInput() {
        String title = binding.titleEditText.getText().toString().trim();
        String url = binding.urlEditText.getText().toString().trim();

        if (title.isEmpty()) {
            binding.titleInputLayout.setError(getString(R.string.error_title_required));
            return false;
        } else {
            binding.titleInputLayout.setError(null);
        }

        if (url.isEmpty()) {
            binding.urlInputLayout.setError(getString(R.string.error_url_required));
            return false;
        } else if (!Patterns.WEB_URL.matcher(url).matches()) {
            binding.urlInputLayout.setError(getString(R.string.error_invalid_url));
            return false;
        } else {
            binding.urlInputLayout.setError(null);
        }

        return true;
    }

    private void saveBookmark() {
        setLoading(true);

        String title = binding.titleEditText.getText().toString().trim();
        String url = binding.urlEditText.getText().toString().trim();

        // The mock API uses 'body' for content, so we'll map our URL to it.
        // The userId is required by the API, we'll use a static value.
        Article article = new Article(1, title, url);

        apiService.saveArticle(article).enqueue(new Callback<Article>() {
            @Override
            public void onResponse(@NonNull Call<Article> call, @NonNull Response<Article> response) {
                setLoading(false);
                if (response.isSuccessful() && response.body() != null) {
                    Toast.makeText(MainActivity.this, R.string.save_success, Toast.LENGTH_LONG).show();
                    // Clear fields on success
                    binding.titleEditText.setText("");
                    binding.urlEditText.setText("");
                    binding.titleInputLayout.setError(null);
                    binding.urlInputLayout.setError(null);
                    binding.titleEditText.clearFocus();
                } else {
                    Toast.makeText(MainActivity.this, R.string.save_failure, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<Article> call, @NonNull Throwable t) {
                setLoading(false);
                Toast.makeText(MainActivity.this, R.string.save_failure, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setLoading(boolean isLoading) {
        if (isLoading) {
            binding.progressBar.setVisibility(View.VISIBLE);
            binding.saveButton.setEnabled(false);
        } else {
            binding.progressBar.setVisibility(View.GONE);
            binding.saveButton.setEnabled(true);
        }
    }
}
