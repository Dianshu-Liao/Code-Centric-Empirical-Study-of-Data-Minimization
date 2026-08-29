package com.example.bugreporter;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.bugreporter.data.BugReportRepository;
import com.example.bugreporter.data.DeviceInfoCollector;
import com.example.bugreporter.data.InstallIdProvider;
import com.example.bugreporter.data.SecureDraftStore;
import com.example.bugreporter.model.BugReport;
import com.example.bugreporter.model.DeviceInfo;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Single-screen bug report form.
 *
 * <p>Data-minimization behaviour:</p>
 * <ul>
 *   <li>Device info is collected and the network is touched <b>only</b> inside
 *       the user-initiated submit callback — never on launch or in a lifecycle
 *       callback.</li>
 *   <li>Drafts are persisted encrypted and cleared on successful submission.</li>
 *   <li>No permission is requested; the only manifest permission (INTERNET) is
 *       install-time.</li>
 * </ul>
 */
public final class MainActivity extends AppCompatActivity {

    private TextInputLayout descriptionLayout;
    private TextInputEditText titleInput;
    private TextInputEditText descriptionInput;
    private MaterialButton submitButton;

    private SecureDraftStore draftStore;
    private BugReportRepository repository;
    private InstallIdProvider installIdProvider;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        titleInput = findViewById(R.id.input_title);
        descriptionInput = findViewById(R.id.input_description);
        descriptionLayout = findViewById(R.id.layout_description);
        submitButton = findViewById(R.id.button_submit);

        draftStore = new SecureDraftStore(this);
        repository = new BugReportRepository(this);
        installIdProvider = new InstallIdProvider(this);

        // Every network + data-collection path is behind this user gesture.
        submitButton.setOnClickListener(v -> onSubmitClicked());
    }

    @Override
    protected void onResume() {
        super.onResume();
        SecureDraftStore.Draft draft = draftStore.load();
        if (draft != null) {
            if (isEmpty(titleInput)) {
                titleInput.setText(draft.title);
            }
            if (isEmpty(descriptionInput)) {
                descriptionInput.setText(draft.description);
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        String title = text(titleInput);
        String description = text(descriptionInput);
        if (!title.isEmpty() || !description.isEmpty()) {
            draftStore.save(title, description);
        }
    }

    private void onSubmitClicked() {
        final String title = text(titleInput);
        final String description = text(descriptionInput);

        if (description.isEmpty()) {
            descriptionLayout.setError(getString(R.string.error_description_required));
            return;
        }
        descriptionLayout.setError(null);
        setSubmitting(true);

        executor.execute(() -> {
            DeviceInfo device = DeviceInfoCollector.collect(getApplicationContext());
            BugReport report = new BugReport(
                    title,
                    description,
                    installIdProvider.get(),
                    device,
                    System.currentTimeMillis());
            // A short-lived / task-specific token would be fetched here per
            // request; this build sends none (null) rather than a long-lived key.
            boolean sent = repository.submit(report, null);

            mainHandler.post(() -> {
                setSubmitting(false);
                if (sent) {
                    draftStore.clear();
                    titleInput.setText("");
                    descriptionInput.setText("");
                    Toast.makeText(this, R.string.submit_success, Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, R.string.submit_queued, Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    private void setSubmitting(boolean submitting) {
        submitButton.setEnabled(!submitting);
        submitButton.setText(submitting ? R.string.submitting : R.string.submit);
    }

    private static boolean isEmpty(TextInputEditText input) {
        return input.getText() == null || input.getText().length() == 0;
    }

    private static String text(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
