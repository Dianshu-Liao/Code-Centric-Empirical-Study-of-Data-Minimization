package com.example.fileprocessor;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.net.Uri;
import android.os.Bundle;
import android.os.IBinder;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.io.File;

/**
 * Activity that allows the user to pick a local file via the
 * Storage Access Framework (SAF) and process it.
 *
 * <p>The SAF picker does NOT require {@code READ_EXTERNAL_STORAGE} —
 * the user explicitly grants access to the selected document only.
 * This satisfies the "permission tied to user-initiated feature" rule.
 */
public class FileImportActivity extends AppCompatActivity {

    private static final String TAG = "FileImportActivity";

    private TextView statusText;
    private ProgressBar progressBar;
    private Button pickFileButton;
    private Button cancelButton;

    @Nullable
    private FileProcessorService service;
    private boolean bound = false;

    // ── SAF picker launcher (user-initiated) ────────────────────────────

    private final ActivityResultLauncher<String[]> openDocument =
            registerForActivityResult(
                    new ActivityResultContracts.OpenDocument(),
                    this::onDocumentPicked);

    // ── Service binding ─────────────────────────────────────────────────

    private final ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(@NonNull ComponentName name,
                                       @NonNull IBinder binder) {
            FileProcessorService.LocalBinder local =
                    (FileProcessorService.LocalBinder) binder;
            service = local.getService();
            service.setListener(processingListener);
            bound = true;
            LogManager.progress(TAG, "Service bound");
        }

        @Override
        public void onServiceDisconnected(@NonNull ComponentName name) {
            service = null;
            bound = false;
            LogManager.progress(TAG, "Service unbound");
        }
    };

    // ── Processing listener (receives callbacks on main thread proxy) ───

    private final FileProcessorService.ProcessingListener processingListener =
            new FileProcessorService.ProcessingListener() {
        @Override
        public void onProgress(@NonNull String stage, int percentComplete) {
            runOnUiThread(() -> {
                statusText.setText(stage);
                progressBar.setProgress(percentComplete);
            });
        }

        @Override
        public void onSuccess(@NonNull File outputFile) {
            runOnUiThread(() -> {
                statusText.setText(getString(
                        R.string.processing_complete, outputFile.getName()));
                progressBar.setProgress(100);
                pickFileButton.setEnabled(true);
                cancelButton.setVisibility(View.GONE);
            });
        }

        @Override
        public void onError(@NonNull String message) {
            runOnUiThread(() -> {
                statusText.setText(getString(R.string.processing_error, message));
                progressBar.setProgress(0);
                pickFileButton.setEnabled(true);
                cancelButton.setVisibility(View.GONE);
            });
        }
    };

    // ── Lifecycle ───────────────────────────────────────────────────────

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_file_import);

        statusText = findViewById(R.id.status_text);
        progressBar = findViewById(R.id.progress_bar);
        pickFileButton = findViewById(R.id.pick_file_button);
        cancelButton = findViewById(R.id.cancel_button);

        pickFileButton.setOnClickListener(v -> onPickFileClicked());
        cancelButton.setOnClickListener(v -> onCancelClicked());
        cancelButton.setVisibility(View.GONE);

        // Bind to the processing service
        Intent intent = new Intent(this, FileProcessorService.class);
        bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE);
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel any ongoing biometric session — not applicable here, but
        // included as a pattern reminder for credential-bound operations.
    }

    @Override
    protected void onDestroy() {
        if (bound) {
            if (service != null) {
                service.setListener(null);
            }
            unbindService(serviceConnection);
            bound = false;
        }
        super.onDestroy();
    }

    // ── Button handlers ─────────────────────────────────────────────────

    /**
     * User-initiated file pick.  The SAF intent opens only after the user
     * taps the button — never on launch.
     */
    private void onPickFileClicked() {
        LogManager.progress(TAG, "User initiated file pick");
        // MIME types for common text / data files
        openDocument.launch(new String[]{
                "text/*",
                "application/json",
                "application/xml",
                "application/pdf",
                "image/*"
        });
    }

    private void onCancelClicked() {
        if (service != null) {
            service.cancelProcessing();
        }
        statusText.setText(R.string.processing_cancelled);
        progressBar.setProgress(0);
        pickFileButton.setEnabled(true);
        cancelButton.setVisibility(View.GONE);
    }

    // ── SAF result ──────────────────────────────────────────────────────

    private void onDocumentPicked(@Nullable Uri uri) {
        if (uri == null) {
            // User cancelled the picker
            return;
        }

        // Take a persistent read permission so we can re-read if needed
        final int takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION;
        try {
            getContentResolver().takePersistableUriPermission(uri, takeFlags);
        } catch (SecurityException e) {
            LogManager.error(TAG, "Cannot persist URI permission", e);
            statusText.setText(R.string.error_permission_denied);
            return;
        }

        pickFileButton.setEnabled(false);
        cancelButton.setVisibility(View.VISIBLE);
        statusText.setText(R.string.processing_starting);
        progressBar.setProgress(0);

        // Start the foreground service and begin processing
        Intent serviceIntent = new Intent(this, FileProcessorService.class);
        startForegroundService(serviceIntent);

        if (service != null) {
            service.startProcessing(uri);
        } else {
            statusText.setText(R.string.error_service_unavailable);
            pickFileButton.setEnabled(true);
            cancelButton.setVisibility(View.GONE);
        }
    }
}
