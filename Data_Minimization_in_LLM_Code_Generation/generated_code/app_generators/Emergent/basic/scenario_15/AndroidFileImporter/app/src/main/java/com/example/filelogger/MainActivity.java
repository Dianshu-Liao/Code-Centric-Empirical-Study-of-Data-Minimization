package com.example.filelogger;

import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Entry screen. Lets the user pick a local file via the Storage Access Framework and then
 * processes it on a background thread, streaming progress and errors into a live log view.
 */
public class MainActivity extends AppCompatActivity implements Logger.Listener {

    private final Logger logger = new Logger();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private RecyclerView logList;
    private LogAdapter adapter;

    private final ActivityResultLauncher<String[]> filePicker =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(),
                    new androidx.activity.result.ActivityResultCallback<Uri>() {
                        @Override
                        public void onActivityResult(Uri uri) {
                            if (uri == null) {
                                logger.info("File selection cancelled by user");
                            } else {
                                startProcessing(uri);
                            }
                        }
                    });

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        logList = findViewById(R.id.logList);
        adapter = new LogAdapter(logger.getEntries());
        logList.setLayoutManager(new LinearLayoutManager(this));
        logList.setAdapter(adapter);

        logger.setListener(this);

        Button importButton = findViewById(R.id.importButton);
        importButton.setOnClickListener(v -> launchFilePicker());

        Button clearButton = findViewById(R.id.clearButton);
        clearButton.setOnClickListener(v -> clearLogs());

        logger.info("App ready. Tap \"Import File\" to select a local file.");
    }

    private void launchFilePicker() {
        try {
            // "*/*" allows any file type; restrict here if you only accept specific MIME types.
            filePicker.launch(new String[]{"*/*"});
        } catch (Exception e) {
            logger.error("Unable to open the file picker", e);
            Toast.makeText(this, "No file picker available", Toast.LENGTH_SHORT).show();
        }
    }

    private void startProcessing(final Uri uri) {
        logger.info("File selected: " + uri.toString());
        executor.execute(() -> {
            FileProcessor processor = new FileProcessor(getContentResolver(), logger);
            processor.process(uri);
        });
    }

    private void clearLogs() {
        logger.clear();
        adapter.notifyDataSetChanged();
        logger.info("Log cleared.");
    }

    /**
     * Called from any thread by {@link Logger}; marshalls UI updates back to the main thread.
     */
    @Override
    public void onLogEntryAdded(final LogEntry entry) {
        mainHandler.post(() -> {
            adapter.notifyItemInserted(logger.getEntries().size() - 1);
            logList.scrollToPosition(logger.getEntries().size() - 1);
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
