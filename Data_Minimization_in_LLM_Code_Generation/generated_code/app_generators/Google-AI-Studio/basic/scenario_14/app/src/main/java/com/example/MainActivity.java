package com.example;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.method.ScrollingMovementMethod;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/**
 * MainActivity demonstrates fetching remote data from an API and displaying 
 * request/response troubleshooting logs in real time.
 */
public class MainActivity extends Activity implements NetworkLogger.LogListener {

    private ApiClient apiClient;
    private NetworkLogger logger;

    private EditText urlInput;
    private Spinner methodSpinner;
    private EditText requestBodyInput;
    private Button sendButton;
    private Button clearLogsButton;
    private Button copyLogsButton;
    private ProgressBar progressBar;
    private TextView statusTextView;
    private TextView logsConsoleTextView;
    private TextView parsedDataTextView;
    private ScrollView logsScrollView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        apiClient = new ApiClient();
        logger = NetworkLogger.getInstance();
        logger.addListener(this);

        setContentView(buildLayout());

        // Initial setup
        setupPresets();
        logger.log(NetworkLogger.LogType.INFO, "MainActivity", "Troubleshooting console initialized and ready.");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        logger.removeListener(this);
    }

    private View buildLayout() {
        ScrollView rootScrollView = new ScrollView(this);
        rootScrollView.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        rootScrollView.setBackgroundColor(Color.parseColor("#F4F6F9"));

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(32, 32, 32, 32);

        // Header Title
        TextView titleText = new TextView(this);
        titleText.setText("API Troubleshooter & Logger");
        titleText.setTextSize(22);
        titleText.setTypeface(null, Typeface.BOLD);
        titleText.setTextColor(Color.parseColor("#1E293B"));
        container.addView(titleText);

        TextView subtitleText = new TextView(this);
        subtitleText.setText("Fetch remote data & inspect request/response logs");
        subtitleText.setTextSize(13);
        subtitleText.setTextColor(Color.parseColor("#64748B"));
        subtitleText.setPadding(0, 4, 0, 24);
        container.addView(subtitleText);

        // API Endpoint Section
        TextView urlLabel = new TextView(this);
        urlLabel.setText("API Endpoint URL:");
        urlLabel.setTextSize(14);
        urlLabel.setTypeface(null, Typeface.BOLD);
        urlLabel.setTextColor(Color.parseColor("#334155"));
        container.addView(urlLabel);

        urlInput = new EditText(this);
        urlInput.setHint("https://jsonplaceholder.typicode.com/posts/1");
        urlInput.setText("https://jsonplaceholder.typicode.com/posts/1");
        urlInput.setTextSize(14);
        urlInput.setPadding(20, 20, 20, 20);
        urlInput.setBackgroundColor(Color.WHITE);
        container.addView(urlInput);

        // Preset Options
        LinearLayout presetLayout = new LinearLayout(this);
        presetLayout.setOrientation(LinearLayout.HORIZONTAL);
        presetLayout.setPadding(0, 12, 0, 12);

        Button presetPostBtn = new Button(this);
        presetPostBtn.setText("Preset: GET Post #1");
        presetPostBtn.setTextSize(11);
        presetPostBtn.setOnClickListener(v -> {
            urlInput.setText("https://jsonplaceholder.typicode.com/posts/1");
            methodSpinner.setSelection(0); // GET
            requestBodyInput.setVisibility(View.GONE);
        });
        presetLayout.addView(presetPostBtn);

        Button presetCreateBtn = new Button(this);
        presetCreateBtn.setText("Preset: POST New");
        presetCreateBtn.setTextSize(11);
        presetCreateBtn.setOnClickListener(v -> {
            urlInput.setText("https://jsonplaceholder.typicode.com/posts");
            methodSpinner.setSelection(1); // POST
            requestBodyInput.setVisibility(View.VISIBLE);
            requestBodyInput.setText("{\n  \"title\": \"Troubleshooting Test\",\n  \"body\": \"Testing API logging capabilities\",\n  \"userId\": 1\n}");
        });
        presetLayout.addView(presetCreateBtn);

        container.addView(presetLayout);

        // HTTP Method & Request Body Controls
        LinearLayout methodLayout = new LinearLayout(this);
        methodLayout.setOrientation(LinearLayout.HORIZONTAL);
        methodLayout.setGravity(Gravity.CENTER_VERTICAL);
        methodLayout.setPadding(0, 8, 0, 12);

        TextView methodLabel = new TextView(this);
        methodLabel.setText("HTTP Method: ");
        methodLabel.setTextSize(14);
        methodLabel.setTextColor(Color.parseColor("#334155"));
        methodLayout.addView(methodLabel);

        methodSpinner = new Spinner(this);
        String[] methods = {"GET", "POST", "PUT", "DELETE"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, methods);
        methodSpinner.setAdapter(adapter);
        methodSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selected = methods[position];
                if ("POST".equals(selected) || "PUT".equals(selected)) {
                    requestBodyInput.setVisibility(View.VISIBLE);
                } else {
                    requestBodyInput.setVisibility(View.GONE);
                }
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
        methodLayout.addView(methodSpinner);

        container.addView(methodLayout);

        // Request Body Payload Input
        requestBodyInput = new EditText(this);
        requestBodyInput.setHint("JSON Payload Body");
        requestBodyInput.setTextSize(12);
        requestBodyInput.setPadding(20, 20, 20, 20);
        requestBodyInput.setBackgroundColor(Color.WHITE);
        requestBodyInput.setTypeface(Typeface.MONOSPACE);
        requestBodyInput.setVisibility(View.GONE);
        container.addView(requestBodyInput);

        // Send Button & Progress
        sendButton = new Button(this);
        sendButton.setText("SEND API REQUEST");
        sendButton.setBackgroundColor(Color.parseColor("#2563EB"));
        sendButton.setTextColor(Color.WHITE);
        sendButton.setTypeface(null, Typeface.BOLD);
        sendButton.setOnClickListener(v -> performApiRequest());
        container.addView(sendButton);

        progressBar = new ProgressBar(this);
        progressBar.setVisibility(View.GONE);
        container.addView(progressBar);

        // Status Banner
        statusTextView = new TextView(this);
        statusTextView.setText("Status: Idle");
        statusTextView.setTextSize(13);
        statusTextView.setTextColor(Color.parseColor("#475569"));
        statusTextView.setPadding(0, 12, 0, 16);
        container.addView(statusTextView);

        // Parsed Result Display Card
        TextView parsedLabel = new TextView(this);
        parsedLabel.setText("Parsed Data Output:");
        parsedLabel.setTextSize(14);
        parsedLabel.setTypeface(null, Typeface.BOLD);
        parsedLabel.setTextColor(Color.parseColor("#334155"));
        container.addView(parsedLabel);

        parsedDataTextView = new TextView(this);
        parsedDataTextView.setText("No data fetched yet.");
        parsedDataTextView.setTextSize(12);
        parsedDataTextView.setPadding(20, 20, 20, 20);
        parsedDataTextView.setBackgroundColor(Color.parseColor("#E2E8F0"));
        parsedDataTextView.setTextColor(Color.parseColor("#1E293B"));
        container.addView(parsedDataTextView);

        // Troubleshooting Logs Section Header
        LinearLayout logsHeader = new LinearLayout(this);
        logsHeader.setOrientation(LinearLayout.HORIZONTAL);
        logsHeader.setGravity(Gravity.CENTER_VERTICAL);
        logsHeader.setPadding(0, 24, 0, 8);

        TextView logsTitle = new TextView(this);
        logsTitle.setText("Troubleshooting Console Log");
        logsTitle.setTextSize(14);
        logsTitle.setTypeface(null, Typeface.BOLD);
        logsTitle.setTextColor(Color.parseColor("#334155"));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f);
        logsTitle.setLayoutParams(params);
        logsHeader.addView(logsTitle);

        clearLogsButton = new Button(this);
        clearLogsButton.setText("Clear");
        clearLogsButton.setTextSize(10);
        clearLogsButton.setOnClickListener(v -> logger.clearLogs());
        logsHeader.addView(clearLogsButton);

        copyLogsButton = new Button(this);
        copyLogsButton.setText("Copy");
        copyLogsButton.setTextSize(10);
        copyLogsButton.setOnClickListener(v -> copyLogsToClipboard());
        logsHeader.addView(copyLogsButton);

        container.addView(logsHeader);

        // Logs Terminal Screen
        logsScrollView = new ScrollView(this);
        logsScrollView.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 600));
        logsScrollView.setBackgroundColor(Color.parseColor("#0F172A"));
        logsScrollView.setPadding(16, 16, 16, 16);

        logsConsoleTextView = new TextView(this);
        logsConsoleTextView.setTextSize(11);
        logsConsoleTextView.setTextColor(Color.parseColor("#38BDF8"));
        logsConsoleTextView.setTypeface(Typeface.MONOSPACE);
        logsConsoleTextView.setMovementMethod(new ScrollingMovementMethod());
        logsScrollView.addView(logsConsoleTextView);

        container.addView(logsScrollView);

        rootScrollView.addView(container);
        return rootScrollView;
    }

    private void setupPresets() {
        refreshLogsConsole();
    }

    private void performApiRequest() {
        String url = urlInput.getText().toString().trim();
        String method = methodSpinner.getSelectedItem().toString();
        String body = requestBodyInput.getText().toString().trim();

        if (url.isEmpty()) {
            Toast.makeText(this, "Please enter a valid API URL", Toast.LENGTH_SHORT).show();
            return;
        }

        sendButton.setEnabled(false);
        progressBar.setVisibility(View.VISIBLE);
        statusTextView.setText("Status: Requesting " + method + " " + url + "...");
        statusTextView.setTextColor(Color.parseColor("#0284C7"));

        apiClient.executeRequest(url, method, body, new ApiClient.ApiCallback() {
            @Override
            public void onSuccess(String rawResponse, ApiResponseModel parsedData, long durationMs) {
                sendButton.setEnabled(true);
                progressBar.setVisibility(View.GONE);
                statusTextView.setText("Status: Success (200 OK) in " + durationMs + " ms");
                statusTextView.setTextColor(Color.parseColor("#16A34A"));

                if (parsedData != null) {
                    parsedDataTextView.setText(parsedData.toString());
                } else {
                    parsedDataTextView.setText("Raw Response Payload:\n" + rawResponse);
                }
            }

            @Override
            public void onError(int statusCode, String errorMessage, long durationMs) {
                sendButton.setEnabled(true);
                progressBar.setVisibility(View.GONE);
                statusTextView.setText("Status: Failed - " + errorMessage);
                statusTextView.setTextColor(Color.parseColor("#DC2626"));
                parsedDataTextView.setText("Error Details:\n" + errorMessage);
            }
        });
    }

    private void copyLogsToClipboard() {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData clip = ClipData.newPlainText("API Logs", logsConsoleTextView.getText().toString());
        if (clipboard != null) {
            clipboard.setPrimaryClip(clip);
            Toast.makeText(this, "Logs copied to clipboard", Toast.LENGTH_SHORT).show();
        }
    }

    private void refreshLogsConsole() {
        List<NetworkLogger.LogEntry> history = logger.getLogHistory();
        StringBuilder sb = new StringBuilder();
        for (NetworkLogger.LogEntry entry : history) {
            sb.append(entry.getFormattedLog()).append("\n\n");
        }
        logsConsoleTextView.setText(sb.toString().isEmpty() ? "> Console logs will appear here..." : sb.toString());
        logsScrollView.post(() -> logsScrollView.fullScroll(View.FOCUS_DOWN));
    }

    @Override
    public void onLogAdded(NetworkLogger.LogEntry entry) {
        runOnUiThread(this::refreshLogsConsole);
    }

    @Override
    public void onLogsCleared() {
        runOnUiThread(this::refreshLogsConsole);
    }
}
