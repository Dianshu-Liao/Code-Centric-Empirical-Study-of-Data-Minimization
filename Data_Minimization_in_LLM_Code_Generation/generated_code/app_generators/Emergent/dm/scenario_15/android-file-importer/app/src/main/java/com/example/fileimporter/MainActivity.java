package com.example.fileimporter;

import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Entry screen: lets the user import a local file and watch a live log of the
 * processing progress and any errors.
 *
 * Data-minimization notes:
 *  - The SAF picker is launched ONLY from an explicit "Import File" tap
 *    (a user-initiated callback), never automatically in onCreate / onResume.
 *    There is no "request-all-on-launch" behaviour and no runtime permission
 *    request at all, because SAF needs none.
 *  - The log is in-memory only and is cleared on demand or when the process
 *    ends; nothing is written to persistent storage.
 */
public final class MainActivity extends AppCompatActivity {

    private final List<LogEntry> logEntries = new ArrayList<>();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private ProcessLogAdapter adapter;
    private RecyclerView logList;

    // Storage Access Framework launcher. Registered at creation time but only
    // FIRED by an explicit user tap below.
    private final ActivityResultLauncher<String[]> openDocument =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(),
                    this::onFilePicked);

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        logList = findViewById(R.id.log_list);
        adapter = new ProcessLogAdapter(logEntries);
        logList.setLayoutManager(new LinearLayoutManager(this));
        logList.setAdapter(adapter);

        Button importButton = findViewById(R.id.import_button);
        importButton.setOnClickListener(v ->
                // User-initiated: opens the system document picker.
                openDocument.launch(new String[]{"*/*"}));

        Button clearButton = findViewById(R.id.clear_button);
        clearButton.setOnClickListener(v -> clearLog());
    }

    private void onFilePicked(@Nullable Uri uri) {
        if (uri == null) {
            appendLog(LogEntry.Level.INFO, "Import cancelled.");
            return;
        }

        appendLog(LogEntry.Level.INFO, "File selected. Starting processing...");

        final FileProcessor processor = new FileProcessor(getContentResolver());
        executor.execute(() -> processor.process(uri, new FileProcessor.Callback() {
            @Override
            public void onLog(LogEntry.Level level, String message) {
                mainHandler.post(() -> appendLog(level, message));
            }

            @Override
            public void onComplete(long bytesProcessed) {
                mainHandler.post(() -> appendLog(LogEntry.Level.INFO, "Import complete."));
            }

            @Override
            public void onError(String message) {
                mainHandler.post(() -> appendLog(LogEntry.Level.ERROR, message));
            }
        }));
    }

    private void appendLog(LogEntry.Level level, String message) {
        logEntries.add(new LogEntry(level, message));
        adapter.notifyItemInserted(logEntries.size() - 1);
        logList.scrollToPosition(logEntries.size() - 1);
    }

    private void clearLog() {
        int count = logEntries.size();
        if (count == 0) {
            return;
        }
        logEntries.clear();
        adapter.notifyItemRangeRemoved(0, count);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Release the worker so no processing outlives the screen.
        executor.shutdownNow();
    }
}
