package com.example.fileprocessor;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fileprocessor.data.ProcessingDatabaseHelper;
import com.example.fileprocessor.data.ProcessingRecord;

import java.util.ArrayList;
import java.util.List;

/**
 * Main (and only) Activity.
 *
 * Permission strategy:
 * - No permissions are requested at launch.
 * - The "Import File" button triggers {@code ACTION_OPEN_DOCUMENT} via SAF,
 *   which does not require any {@code <uses-permission>} declarations.
 * - Every sensitive operation is tied to a user-initiated UI action.
 */
public final class MainActivity extends AppCompatActivity {

    private static final int HISTORY_LIMIT = 50;

    private Button importButton;
    private Button clearButton;
    private ProgressBar processingBar;
    private TextView statusText;
    private RecyclerView historyRecycler;
    private HistoryAdapter historyAdapter;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    // ---------- SAF launcher (user-triggered only) ----------

    private final ActivityResultLauncher<String[]> openDocumentLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.OpenDocument(),
                    this::onDocumentSelected
            );

    // ---------- Lifecycle ----------

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        importButton = findViewById(R.id.btn_import);
        clearButton = findViewById(R.id.btn_clear);
        processingBar = findViewById(R.id.progress_bar);
        statusText = findViewById(R.id.status_text);
        historyRecycler = findViewById(R.id.recycler_history);

        historyAdapter = new HistoryAdapter();
        historyRecycler.setLayoutManager(new LinearLayoutManager(this));
        historyRecycler.setAdapter(historyAdapter);

        // Import file — user-initiated, tied to a button click.
        importButton.setOnClickListener(v -> onImportClicked());

        // Clear all history — user-initiated.
        clearButton.setOnClickListener(v -> onClearClicked());

        loadHistory();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // No ongoing authentication or biometric sessions to cancel.
        // If a background service were running, we would cancel it here.
    }

    // ---------- User actions ----------

    /**
     * User tapped "Import File" — launch SAF picker.
     * No storage permission request; SAF handles access mediation.
     */
    private void onImportClicked() {
        ProcessingLogger.info("User initiated file import.");
        openDocumentLauncher.launch(new String[]{"*/*"});
    }

    /**
     * SAF callback — user selected a document.
     */
    private void onDocumentSelected(@Nullable android.net.Uri uri) {
        if (uri == null) {
            ProcessingLogger.info("User cancelled file selection.");
            return;
        }

        FileImportHelper.ImportedFile file = FileImportHelper.resolve(this, uri);
        if (file == null) {
            statusText.setText(R.string.error_cannot_open);
            return;
        }

        // Begin processing in the background.
        processingBar.setVisibility(View.VISIBLE);
        statusText.setText(getString(R.string.processing_file, file.displayName));

        FileProcessorService.process(this, uri, file.displayName,
                new FileProcessorService.ProgressListener() {
            @Override
            public void onProgress(long recordId, int percent, @NonNull String status) {
                mainHandler.post(() -> {
                    processingBar.setProgress(percent);
                    statusText.setText(getString(R.string.progress_fmt,
                            file.displayName, percent));
                });
            }

            @Override
            public void onComplete(long recordId, @NonNull String summary) {
                mainHandler.post(() -> {
                    processingBar.setVisibility(View.INVISIBLE);
                    statusText.setText(getString(R.string.completed, file.displayName));
                    loadHistory();
                });
            }

            @Override
            public void onError(long recordId, @NonNull String errorMessage) {
                mainHandler.post(() -> {
                    processingBar.setVisibility(View.INVISIBLE);
                    statusText.setText(getString(R.string.error_fmt,
                            file.displayName, errorMessage));
                    loadHistory();
                });
            }
        });
    }

    private void onClearClicked() {
        int deleted = ProcessingDatabaseHelper.getInstance(this).deleteAll();
        ProcessingLogger.info("User cleared " + deleted + " processing records.");
        statusText.setText(R.string.history_cleared);
        processingBar.setVisibility(View.INVISIBLE);
        loadHistory();
    }

    // ---------- History ----------

    private void loadHistory() {
        List<ProcessingRecord> records =
                ProcessingDatabaseHelper.getInstance(this).queryRecent(HISTORY_LIMIT);
        historyAdapter.setRecords(records);
    }

    // ---------- RecyclerView adapter ----------

    private static final class HistoryAdapter
            extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {

        @NonNull
        private List<ProcessingRecord> records = new ArrayList<>();

        void setRecords(@NonNull List<ProcessingRecord> records) {
            this.records = records;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull android.view.ViewGroup parent, int viewType) {
            View view = android.view.LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_record, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            holder.bind(records.get(position));
        }

        @Override
        public int getItemCount() {
            return records.size();
        }

        static final class ViewHolder extends RecyclerView.ViewHolder {
            private final TextView fileNameView;
            private final TextView statusView;
            private final ProgressBar progressView;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                fileNameView = itemView.findViewById(R.id.tv_file_name);
                statusView = itemView.findViewById(R.id.tv_status);
                progressView = itemView.findViewById(R.id.pb_item);
            }

            void bind(@NonNull ProcessingRecord record) {
                fileNameView.setText(record.getFileName());

                String status = record.getStatus();
                if ("COMPLETED".equals(status)) {
                    statusView.setText(R.string.status_completed);
                } else if (status != null && status.startsWith("ERROR")) {
                    statusView.setText(status);
                } else {
                    statusView.setText(status);
                }

                progressView.setProgress(record.getProgressPercent());
                if (record.getProgressPercent() >= 100) {
                    progressView.setVisibility(View.INVISIBLE);
                } else {
                    progressView.setVisibility(View.VISIBLE);
                }
            }
        }
    }
}
