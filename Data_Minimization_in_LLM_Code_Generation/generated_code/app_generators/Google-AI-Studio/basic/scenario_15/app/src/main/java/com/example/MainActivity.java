package com.example;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity implements FileProcessorManager.ProcessorCallback {

    private Button btnPickFiles;
    private Button btnDemoImport;
    private Button btnCancel;
    private Button btnCopyLogs;
    private Button btnClearLogs;

    private TextView tvStatusTitle;
    private TextView tvPercent;
    private TextView tvFileStatus;
    private TextView tvSuccessCount;
    private TextView tvErrorCount;
    private TextView tvLogHeader;

    private ProgressBar progressBar;
    private Spinner spinnerFilter;
    private ListView lvLogs;

    private FileProcessorManager processorManager;
    private LogAdapter logAdapter;

    private final List<LogEntry> allLogs = new ArrayList<>();
    private final List<LogEntry> filteredLogs = new ArrayList<>();

    private int currentSuccess = 0;
    private int currentErrors = 0;
    private boolean isProcessing = false;

    private ActivityResultLauncher<Intent> filePickerLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        setupFilePickerLauncher();
        setupListeners();

        processorManager = new FileProcessorManager(this);
        logAdapter = new LogAdapter(this, filteredLogs);
        lvLogs.setAdapter(logAdapter);

        setupFilterSpinner();
        addInitialSystemLog();
    }

    private void initViews() {
        btnPickFiles = findViewById(R.id.btn_pick_files);
        btnDemoImport = findViewById(R.id.btn_demo_import);
        btnCancel = findViewById(R.id.btn_cancel);
        btnCopyLogs = findViewById(R.id.btn_copy_logs);
        btnClearLogs = findViewById(R.id.btn_clear_logs);

        tvStatusTitle = findViewById(R.id.tv_status_title);
        tvPercent = findViewById(R.id.tv_percent);
        tvFileStatus = findViewById(R.id.tv_file_status);
        tvSuccessCount = findViewById(R.id.tv_success_count);
        tvErrorCount = findViewById(R.id.tv_error_count);
        tvLogHeader = findViewById(R.id.tv_log_header);

        progressBar = findViewById(R.id.progress_bar);
        spinnerFilter = findViewById(R.id.spinner_filter);
        lvLogs = findViewById(R.id.lv_logs);
    }

    private void setupFilePickerLauncher() {
        filePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        Intent data = result.getData();
                        List<Uri> selectedUris = new ArrayList<>();

                        if (data.getClipData() != null) {
                            int count = data.getClipData().getItemCount();
                            for (int i = 0; i < count; i++) {
                                selectedUris.add(data.getClipData().getItemAt(i).getUri());
                            }
                        } else if (data.getData() != null) {
                            selectedUris.add(data.getData());
                        }

                        if (!selectedUris.isEmpty()) {
                            startUriProcessing(selectedUris);
                        } else {
                            Toast.makeText(this, "No files selected.", Toast.LENGTH_SHORT).show();
                        }
                    }
                }
        );
    }

    private void setupListeners() {
        btnPickFiles.setOnClickListener(v -> openFilePicker());
        btnDemoImport.setOnClickListener(v -> startDemoImport());
        btnCancel.setOnClickListener(v -> cancelProcessing());
        btnCopyLogs.setOnClickListener(v -> copyLogsToClipboard());
        btnClearLogs.setOnClickListener(v -> clearAllLogs());
    }

    private void setupFilterSpinner() {
        String[] filterOptions = {"All Logs", "Info Only", "Success Only", "Warnings Only", "Errors Only"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, filterOptions);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFilter.setAdapter(adapter);

        spinnerFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                applyLogFilter(position);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void addInitialSystemLog() {
        onLogAdded(new LogEntry(LogLevel.INFO, "App initialized. Ready to process local files."));
    }

    private void openFilePicker() {
        if (isProcessing) {
            Toast.makeText(this, "An import job is already running.", Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        filePickerLauncher.launch(Intent.createChooser(intent, "Select Files to Import"));
    }

    private void startUriProcessing(List<Uri> uris) {
        setProcessingState(true);
        currentSuccess = 0;
        currentErrors = 0;
        updateCountsUI();

        onLogAdded(new LogEntry(LogLevel.INFO, "User selected " + uris.size() + " local file(s) for import."));
        processorManager.processUris(uris, this);
    }

    private void startDemoImport() {
        if (isProcessing) {
            Toast.makeText(this, "An import job is already running.", Toast.LENGTH_SHORT).show();
            return;
        }

        setProcessingState(true);
        currentSuccess = 0;
        currentErrors = 0;
        updateCountsUI();

        processorManager.processDemoBatch(this);
    }

    private void cancelProcessing() {
        if (isProcessing && processorManager != null) {
            processorManager.cancel();
            btnCancel.setEnabled(false);
            tvFileStatus.setText("Cancelling import job...");
        }
    }

    private void setProcessingState(boolean processing) {
        isProcessing = processing;
        btnPickFiles.setEnabled(!processing);
        btnDemoImport.setEnabled(!processing);
        btnCancel.setVisibility(processing ? View.VISIBLE : View.GONE);
        btnCancel.setEnabled(processing);

        if (processing) {
            tvStatusTitle.setText("Status: Processing...");
            progressBar.setProgress(0);
            tvPercent.setText("0%");
        }
    }

    @Override
    public void onLogAdded(LogEntry logEntry) {
        allLogs.add(logEntry);
        applyLogFilter(spinnerFilter.getSelectedItemPosition());
        tvLogHeader.setText("Execution Logs (" + allLogs.size() + ")");

        // Scroll to the latest log
        lvLogs.post(() -> lvLogs.setSelection(logAdapter.getCount() - 1));
    }

    @Override
    public void onProgressUpdate(int currentFileIndex, int totalFiles, int progressPercent, String currentFileName) {
        if (totalFiles > 0) {
            int overallPercent = (int) (((currentFileIndex * 100.0) + progressPercent) / totalFiles);
            overallPercent = Math.min(100, Math.max(0, overallPercent));

            progressBar.setProgress(overallPercent);
            tvPercent.setText(overallPercent + "%");
            tvFileStatus.setText("File " + Math.min(currentFileIndex + 1, totalFiles) + " of " + totalFiles + ": " + currentFileName);
        }
    }

    @Override
    public void onCompleted(int totalSuccess, int totalErrors, boolean isCancelled) {
        setProcessingState(false);
        currentSuccess = totalSuccess;
        currentErrors = totalErrors;
        updateCountsUI();

        if (isCancelled) {
            tvStatusTitle.setText("Status: Cancelled");
            tvFileStatus.setText("Import task was cancelled.");
        } else {
            tvStatusTitle.setText("Status: Completed");
            progressBar.setProgress(100);
            tvPercent.setText("100%");
            tvFileStatus.setText("Job finished: " + totalSuccess + " imported, " + totalErrors + " errors.");
        }
    }

    private void updateCountsUI() {
        tvSuccessCount.setText("Success: " + currentSuccess);
        tvErrorCount.setText("Errors: " + currentErrors);
    }

    private void applyLogFilter(int filterIndex) {
        filteredLogs.clear();
        for (LogEntry entry : allLogs) {
            switch (filterIndex) {
                case 1: // Info
                    if (entry.getLevel() == LogLevel.INFO) filteredLogs.add(entry);
                    break;
                case 2: // Success
                    if (entry.getLevel() == LogLevel.SUCCESS) filteredLogs.add(entry);
                    break;
                case 3: // Warnings
                    if (entry.getLevel() == LogLevel.WARNING) filteredLogs.add(entry);
                    break;
                case 4: // Errors
                    if (entry.getLevel() == LogLevel.ERROR) filteredLogs.add(entry);
                    break;
                case 0: // All
                default:
                    filteredLogs.add(entry);
                    break;
            }
        }
        logAdapter.notifyDataSetChanged();
    }

    private void copyLogsToClipboard() {
        if (allLogs.isEmpty()) {
            Toast.makeText(this, "Log history is empty.", Toast.LENGTH_SHORT).show();
            return;
        }

        StringBuilder sb = new StringBuilder();
        for (LogEntry entry : allLogs) {
            sb.append(entry.toString()).append("\n");
        }

        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData clip = ClipData.newPlainText("File Import Logs", sb.toString());
        if (clipboard != null) {
            clipboard.setPrimaryClip(clip);
            Toast.makeText(this, "Logs copied to clipboard (" + allLogs.size() + " entries).", Toast.LENGTH_SHORT).show();
        }
    }

    private void clearAllLogs() {
        allLogs.clear();
        filteredLogs.clear();
        logAdapter.notifyDataSetChanged();
        tvLogHeader.setText("Execution Logs (0)");
        Toast.makeText(this, "Logs cleared.", Toast.LENGTH_SHORT).show();
    }
}
