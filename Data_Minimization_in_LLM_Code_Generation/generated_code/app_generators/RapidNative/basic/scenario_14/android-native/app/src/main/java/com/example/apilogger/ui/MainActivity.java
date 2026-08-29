package com.example.apilogger.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.apilogger.R;
import com.example.apilogger.model.ApiLogEntry;
import com.example.apilogger.network.ApiClient;
import com.example.apilogger.util.LogFileExporter;
import com.example.apilogger.util.LogRepository;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity implements LogAdapter.OnLogClickListener {

    private EditText urlInput;
    private EditText requestBodyInput;
    private Button getButton;
    private Button postButton;
    private Button clearButton;
    private Button exportButton;
    private RecyclerView logRecyclerView;
    private TextView emptyView;
    private ProgressBar progressBar;

    private LogRepository logRepository;
    private ApiClient apiClient;
    private LogAdapter logAdapter;
    private LogFileExporter logFileExporter;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Bind views
        urlInput = findViewById(R.id.url_input);
        requestBodyInput = findViewById(R.id.request_body_input);
        getButton = findViewById(R.id.btn_get);
        postButton = findViewById(R.id.btn_post);
        clearButton = findViewById(R.id.btn_clear);
        exportButton = findViewById(R.id.btn_export);
        logRecyclerView = findViewById(R.id.log_recycler);
        emptyView = findViewById(R.id.empty_view);
        progressBar = findViewById(R.id.progress_bar);

        // Initialize repository and client
        logRepository = new LogRepository();
        apiClient = new ApiClient(logRepository);
        logFileExporter = new LogFileExporter(logRepository);

        // Setup RecyclerView
        logAdapter = new LogAdapter(this);
        logRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        logRecyclerView.setAdapter(logAdapter);

        // Listen for new logs
        logRepository.addListener(new LogRepository.OnLogUpdatedListener() {
            @Override
            public void onLogAdded(ApiLogEntry entry) {
                mainHandler.post(() -> {
                    logAdapter.addLog(entry);
                    updateEmptyState();
                });
            }

            @Override
            public void onLogsCleared() {
                mainHandler.post(() -> {
                    logAdapter.clear();
                    updateEmptyState();
                });
            }
        });

        // Button listeners
        getButton.setOnClickListener(v -> executeGetRequest());
        postButton.setOnClickListener(v -> executePostRequest());
        clearButton.setOnClickListener(v -> {
            logRepository.clear();
            Toast.makeText(this, "Logs cleared", Toast.LENGTH_SHORT).show();
        });
        exportButton.setOnClickListener(v -> exportLogs());

        updateEmptyState();
    }

    private void executeGetRequest() {
        String url = urlInput.getText().toString().trim();
        if (url.isEmpty()) {
            urlInput.setError("Enter a URL");
            return;
        }

        setLoading(true);

        executor.execute(() -> {
            try {
                Map<String, String> headers = buildDefaultHeaders();
                ApiClient.ApiResult result = apiClient.executeGet(url, headers);
                mainHandler.post(() -> {
                    setLoading(false);
                    showResultDialog("GET " + url, result);
                });
            } catch (IOException e) {
                mainHandler.post(() -> {
                    setLoading(false);
                    Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void executePostRequest() {
        String url = urlInput.getText().toString().trim();
        if (url.isEmpty()) {
            urlInput.setError("Enter a URL");
            return;
        }

        String body = requestBodyInput.getText().toString().trim();
        setLoading(true);

        executor.execute(() -> {
            try {
                Map<String, String> headers = buildDefaultHeaders();
                ApiClient.ApiResult result = apiClient.executePost(url,
                        body.isEmpty() ? "{}" : body, headers);
                mainHandler.post(() -> {
                    setLoading(false);
                    showResultDialog("POST " + url, result);
                });
            } catch (IOException e) {
                mainHandler.post(() -> {
                    setLoading(false);
                    Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private Map<String, String> buildDefaultHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "application/json");
        headers.put("User-Agent", "ApiLogger-Android/1.0");
        return headers;
    }

    private void showResultDialog(String title, ApiClient.ApiResult result) {
        String statusLine = "Status: " + result.getCode() +
                (result.isSuccess() ? " ✓" : " ✗");
        String body = result.getBody();

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(title);
        builder.setMessage(statusLine + "\n\n" + body);
        builder.setPositiveButton("OK", null);
        builder.show();
    }

    private void exportLogs() {
        if (logRepository.size() == 0) {
            Toast.makeText(this, "No logs to export", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);

        executor.execute(() -> {
            try {
                File file = logFileExporter.exportToFile(this);
                mainHandler.post(() -> {
                    setLoading(false);
                    Toast.makeText(this,
                            "Exported to: " + file.getAbsolutePath(),
                            Toast.LENGTH_LONG).show();
                });
            } catch (IOException e) {
                mainHandler.post(() -> {
                    setLoading(false);
                    Toast.makeText(this,
                            "Export failed: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    @Override
    public void onLogClick(ApiLogEntry entry) {
        StringBuilder sb = new StringBuilder();
        sb.append("Type: ").append(entry.getLogType()).append("\n");
        sb.append("Time: ").append(entry.getFormattedTimestamp()).append("\n");
        sb.append("Method: ").append(entry.getMethod()).append("\n");
        sb.append("URL: ").append(entry.getUrl()).append("\n");

        if (entry.getLogType() == ApiLogEntry.LogType.ERROR) {
            sb.append("\n── ERROR ──\n");
            sb.append(entry.getErrorMessage()).append("\n");
        }

        if (!entry.getRequestHeaders().isEmpty()) {
            sb.append("\n── Request Headers ──\n");
            sb.append(entry.getRequestHeaders()).append("\n");
        }

        if (!entry.getRequestBody().isEmpty()) {
            sb.append("\n── Request Body ──\n");
            sb.append(entry.getRequestBody()).append("\n");
        }

        if (entry.getLogType() == ApiLogEntry.LogType.RESPONSE) {
            sb.append("\n── Response ──\n");
            sb.append("Code: ").append(entry.getResponseCode()).append("\n");
            sb.append("Duration: ").append(entry.getDurationMs()).append("ms\n");
            if (!entry.getResponseHeaders().isEmpty()) {
                sb.append("\n── Response Headers ──\n");
                sb.append(entry.getResponseHeaders()).append("\n");
            }
            if (!entry.getResponseBody().isEmpty()) {
                sb.append("\n── Response Body ──\n");
                sb.append(entry.getResponseBody()).append("\n");
            }
        }

        new AlertDialog.Builder(this)
                .setTitle("Log Detail")
                .setMessage(sb.toString())
                .setPositiveButton("OK", null)
                .show();
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        getButton.setEnabled(!loading);
        postButton.setEnabled(!loading);
    }

    private void updateEmptyState() {
        if (logRepository.size() == 0) {
            emptyView.setVisibility(View.VISIBLE);
            logRecyclerView.setVisibility(View.GONE);
        } else {
            emptyView.setVisibility(View.GONE);
            logRecyclerView.setVisibility(View.VISIBLE);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
