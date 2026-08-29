package com.example.apilogger;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.apilogger.model.Post;
import com.example.apilogger.network.ApiCallback;
import com.example.apilogger.network.ApiClient;
import com.example.apilogger.util.AppLogger;

import java.util.ArrayList;
import java.util.List;

/**
 * Entry point of the application. It triggers a remote API call, shows the
 * result in a list and relies on {@link AppLogger} to record request/response
 * information for troubleshooting.
 */
public class MainActivity extends AppCompatActivity {

    private ApiClient apiClient;

    private Button fetchButton;
    private ProgressBar progressBar;
    private TextView statusText;
    private ListView listView;
    private ArrayAdapter<String> adapter;
    private final List<String> items = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        apiClient = new ApiClient();

        fetchButton = findViewById(R.id.fetch_button);
        progressBar = findViewById(R.id.progress_bar);
        statusText = findViewById(R.id.status_text);
        listView = findViewById(R.id.post_list);

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, items);
        listView.setAdapter(adapter);

        fetchButton.setOnClickListener(v -> loadPosts());

        // Kick off an initial load automatically.
        loadPosts();
    }

    private void loadPosts() {
        setLoading(true);
        statusText.setText(R.string.status_loading);
        AppLogger.info("User triggered a data fetch.");

        apiClient.fetchPosts(new ApiCallback() {
            @Override
            public void onSuccess(@NonNull List<Post> posts) {
                setLoading(false);
                items.clear();
                for (Post post : posts) {
                    items.add(post.toString());
                }
                adapter.notifyDataSetChanged();
                statusText.setText(getString(R.string.status_loaded, posts.size()));
                AppLogger.info("UI updated with " + posts.size() + " items.");
            }

            @Override
            public void onError(@NonNull String message) {
                setLoading(false);
                statusText.setText(getString(R.string.status_error, message));
                Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show();
                AppLogger.error("UI received error: " + message, null);
            }
        });
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        fetchButton.setEnabled(!loading);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (apiClient != null) {
            apiClient.shutdown();
        }
    }
}
