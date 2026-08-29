package com.example.fileimportlogger;

import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private final List<Uri> selectedUris = new ArrayList<>();
    private final FileProcessor fileProcessor = new FileProcessor();

    private LogAdapter logAdapter;
    private Button selectFilesButton;
    private Button processButton;
    private Button clearLogsButton;
    private ProgressBar progressBar;
    private TextView summaryText;

    private final ActivityResultLauncher<String[]> pickFilesLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenMultipleDocuments(), this::onFilesPicked);

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTitle("File Import Logger");
        setContentView(buildContentView());
        appendLog(LogMessage.Level.INFO, "App ready. Select local files to import.");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        fileProcessor.shutdown();
    }

    private View buildContentView() {
        int spacing = dp(10);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(spacing, spacing, spacing, spacing);
        root.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        LinearLayout actionsRow = new LinearLayout(this);
        actionsRow.setOrientation(LinearLayout.HORIZONTAL);
        actionsRow.setGravity(Gravity.CENTER_VERTICAL);
        actionsRow.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        selectFilesButton = new Button(this);
        selectFilesButton.setText("Import Local Files");
        selectFilesButton.setOnClickListener(v -> launchFilePicker());
        actionsRow.addView(selectFilesButton, weightedParams(1f, spacing));

        processButton = new Button(this);
        processButton.setText("Start Processing");
        processButton.setEnabled(false);
        processButton.setOnClickListener(v -> startProcessing());
        actionsRow.addView(processButton, weightedParams(1f, spacing));

        clearLogsButton = new Button(this);
        clearLogsButton.setText("Clear Logs");
        clearLogsButton.setOnClickListener(v -> clearLogs());
        actionsRow.addView(clearLogsButton, weightedParams(1f, 0));

        summaryText = new TextView(this);
        summaryText.setText("Selected files: 0");
        summaryText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        LinearLayout.LayoutParams summaryParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        summaryParams.topMargin = spacing;
        summaryText.setLayoutParams(summaryParams);

        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setProgress(0);
        LinearLayout.LayoutParams progressParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        progressParams.topMargin = spacing;
        progressBar.setLayoutParams(progressParams);

        RecyclerView logsView = new RecyclerView(this);
        logsView.setLayoutManager(new LinearLayoutManager(this));
        logAdapter = new LogAdapter();
        logsView.setAdapter(logAdapter);
        LinearLayout.LayoutParams logsParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0
        );
        logsParams.weight = 1f;
        logsParams.topMargin = spacing;
        logsView.setLayoutParams(logsParams);

        root.addView(actionsRow);
        root.addView(summaryText);
        root.addView(progressBar);
        root.addView(logsView);

        return root;
    }

    private void launchFilePicker() {
        if (fileProcessor.isBusy()) {
            Toast.makeText(this, "Processing is running.", Toast.LENGTH_SHORT).show();
            return;
        }
        pickFilesLauncher.launch(new String[]{"*/*"});
    }

    private void onFilesPicked(@Nullable List<Uri> uris) {
        selectedUris.clear();
        if (uris != null) {
            selectedUris.addAll(uris);
        }
        processButton.setEnabled(!selectedUris.isEmpty());
        progressBar.setProgress(0);
        summaryText.setText(String.format(Locale.getDefault(), "Selected files: %d", selectedUris.size()));

        if (selectedUris.isEmpty()) {
            appendLog(LogMessage.Level.INFO, "No files selected.");
            return;
        }

        appendLog(
                LogMessage.Level.INFO,
                String.format(Locale.getDefault(), "Imported %d local files.", selectedUris.size())
        );
    }

    private void startProcessing() {
        if (selectedUris.isEmpty()) {
            appendLog(LogMessage.Level.ERROR, "Please import files first.");
            return;
        }
        if (fileProcessor.isBusy()) {
            appendLog(LogMessage.Level.ERROR, "Processing already running.");
            return;
        }

        setControlsEnabled(false);
        progressBar.setProgress(0);
        appendLog(LogMessage.Level.INFO, "Processing started.");

        fileProcessor.processFiles(this, new ArrayList<>(selectedUris), new FileProcessor.Callback() {
            @Override
            public void onProgress(int current, int total, String message) {
                runOnUiThread(() -> {
                    int percent = total <= 0 ? 0 : (int) ((current * 100f) / total);
                    progressBar.setProgress(percent);
                    summaryText.setText(String.format(
                            Locale.getDefault(),
                            "Processing %d/%d (%d%%)",
                            current,
                            total,
                            percent
                    ));
                    appendLog(LogMessage.Level.PROGRESS, message);
                });
            }

            @Override
            public void onError(int current, int total, String message, Throwable throwable) {
                runOnUiThread(() -> {
                    progressBar.setProgress(total <= 0 ? 0 : (int) ((current * 100f) / total));
                    String text = message;
                    if (throwable != null && !TextUtils.isEmpty(throwable.getClass().getSimpleName())) {
                        text = message + " [" + throwable.getClass().getSimpleName() + "]";
                    }
                    appendLog(LogMessage.Level.ERROR, text);
                });
            }

            @Override
            public void onCompleted(int successCount, int errorCount) {
                runOnUiThread(() -> {
                    setControlsEnabled(true);
                    summaryText.setText(String.format(
                            Locale.getDefault(),
                            "Completed. Success=%d, Errors=%d",
                            successCount,
                            errorCount
                    ));
                    progressBar.setProgress(100);
                    appendLog(
                            LogMessage.Level.INFO,
                            String.format(
                                    Locale.getDefault(),
                                    "Processing finished. Success=%d, Errors=%d",
                                    successCount,
                                    errorCount
                            )
                    );
                });
            }
        });
    }

    private void clearLogs() {
        logAdapter.clear();
        progressBar.setProgress(0);
        summaryText.setText(String.format(Locale.getDefault(), "Selected files: %d", selectedUris.size()));
        appendLog(LogMessage.Level.INFO, "Logs cleared.");
    }

    private void setControlsEnabled(boolean enabled) {
        selectFilesButton.setEnabled(enabled);
        processButton.setEnabled(enabled && !selectedUris.isEmpty());
        clearLogsButton.setEnabled(enabled);
    }

    private void appendLog(LogMessage.Level level, String message) {
        logAdapter.add(new LogMessage(level, message));
    }

    private LinearLayout.LayoutParams weightedParams(float weight, int rightMargin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.weight = weight;
        params.rightMargin = rightMargin;
        return params;
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value,
                getResources().getDisplayMetrics()
        );
    }
}
