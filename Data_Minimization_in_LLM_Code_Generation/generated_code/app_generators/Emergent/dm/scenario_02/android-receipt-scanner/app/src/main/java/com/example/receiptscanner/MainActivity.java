package com.example.receiptscanner;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.receiptscanner.data.ExpenseRepository;
import com.example.receiptscanner.model.Expense;
import com.example.receiptscanner.security.BiometricAuthManager;
import com.example.receiptscanner.ui.ExpenseAdapter;
import com.example.receiptscanner.util.SecureLog;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Home screen: biometric-gated list of locally stored expenses, plus a
 * user-initiated "Scan Receipt" action.
 *
 * Compliance highlights in this file:
 *  - The CAMERA permission is requested ONLY inside {@link #onScanClicked()},
 *    i.e. from a user tap — never in onCreate/onResume or any lifecycle method
 *    (no "request-all-on-launch").
 *  - Content is gated behind {@link BiometricAuthManager}; the prompt is
 *    cancelled in {@link #onPause()}.
 */
public class MainActivity extends AppCompatActivity {

    private ExpenseRepository repo;
    private ExpenseAdapter adapter;
    private BiometricAuthManager biometric;
    private final ExecutorService io = Executors.newSingleThreadExecutor();

    private RecyclerView recycler;
    private View lockedView;
    private TextView emptyView;

    private boolean unlocked = false;

    // Camera permission requested strictly on user action (scan tap).
    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(),
                    granted -> {
                        if (granted) {
                            launchScanner();
                        } else {
                            handleCameraDenied();
                        }
                    });

    private final ActivityResultLauncher<Intent> scanLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                            String path = result.getData()
                                    .getStringExtra(ScanActivity.EXTRA_IMAGE_PATH);
                            if (path != null) {
                                showAddExpenseDialog(path);
                            }
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repo = new ExpenseRepository(this);
        biometric = new BiometricAuthManager(this);

        recycler = findViewById(R.id.expense_list);
        lockedView = findViewById(R.id.locked_view);
        emptyView = findViewById(R.id.empty_view);

        adapter = new ExpenseAdapter();
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);

        FloatingActionButton fab = findViewById(R.id.fab_scan);
        fab.setOnClickListener(v -> onScanClicked());

        findViewById(R.id.btn_unlock).setOnClickListener(v -> promptUnlock());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!unlocked) {
            promptUnlock();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Compliance: never leave a biometric session pending across pause.
        biometric.cancel();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        io.shutdownNow();
    }

    // ---------------------------------------------------------------------
    //  Unlock flow
    // ---------------------------------------------------------------------

    private void promptUnlock() {
        if (!biometric.canAuthenticate()) {
            // No secure lock on the device: keep content locked and inform user.
            showLocked(getString(R.string.no_device_lock));
            return;
        }
        biometric.authenticate(new BiometricAuthManager.AuthCallback() {
            @Override
            public void onSuccess() {
                unlocked = true;
                showUnlocked();
                loadExpenses();
            }

            @Override
            public void onFailure(String reason) {
                showLocked(getString(R.string.locked_hint));
            }
        });
    }

    private void showLocked(String hint) {
        lockedView.setVisibility(View.VISIBLE);
        recycler.setVisibility(View.GONE);
        emptyView.setVisibility(View.GONE);
        TextView hintView = findViewById(R.id.locked_hint);
        hintView.setText(hint);
    }

    private void showUnlocked() {
        lockedView.setVisibility(View.GONE);
        recycler.setVisibility(View.VISIBLE);
    }

    // ---------------------------------------------------------------------
    //  Data
    // ---------------------------------------------------------------------

    private void loadExpenses() {
        io.execute(() -> {
            repo.purgeExpired(); // enforce retention policy on every load
            final List<Expense> page = repo.getPage(0, 50);
            runOnUiThread(() -> {
                adapter.setItems(page);
                emptyView.setVisibility(page.isEmpty() ? View.VISIBLE : View.GONE);
            });
        });
    }

    private void saveExpense(String imagePath, String merchant, long amountMinor,
                             String currency) {
        io.execute(() -> {
            Expense e = new Expense(merchant, amountMinor, currency, imagePath,
                    System.currentTimeMillis());
            repo.insert(e);
            runOnUiThread(this::loadExpenses);
        });
    }

    // ---------------------------------------------------------------------
    //  Scan flow (user-initiated permission handling)
    // ---------------------------------------------------------------------

    private void onScanClicked() {
        if (!unlocked) {
            promptUnlock();
            return;
        }
        int state = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA);
        if (state == PackageManager.PERMISSION_GRANTED) {
            launchScanner();
        } else if (shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.perm_camera_title)
                    .setMessage(R.string.perm_camera_rationale)
                    .setPositiveButton(R.string.allow,
                            (d, w) -> cameraPermissionLauncher.launch(Manifest.permission.CAMERA))
                    .setNegativeButton(R.string.not_now, null)
                    .show();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void handleCameraDenied() {
        if (shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
            // Denied once, can ask again later — degrade gracefully.
            Toast.makeText(this, R.string.perm_camera_denied, Toast.LENGTH_LONG).show();
        } else {
            // Permanently denied → guide the user to Settings (with a button).
            new AlertDialog.Builder(this)
                    .setTitle(R.string.perm_camera_title)
                    .setMessage(R.string.perm_camera_blocked)
                    .setPositiveButton(R.string.open_settings, (d, w) -> {
                        Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", getPackageName(), null));
                        startActivity(i);
                    })
                    .setNegativeButton(R.string.not_now, null)
                    .show();
        }
    }

    private void launchScanner() {
        scanLauncher.launch(new Intent(this, ScanActivity.class));
    }

    // ---------------------------------------------------------------------
    //  Add-expense dialog
    // ---------------------------------------------------------------------

    private void showAddExpenseDialog(final String imagePath) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, 0);

        final EditText merchantInput = new EditText(this);
        merchantInput.setHint(R.string.hint_merchant);
        merchantInput.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_WORDS);

        final EditText amountInput = new EditText(this);
        amountInput.setHint(R.string.hint_amount);
        amountInput.setInputType(InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        box.addView(merchantInput);
        box.addView(amountInput);

        new AlertDialog.Builder(this)
                .setTitle(R.string.add_expense_title)
                .setView(box)
                .setPositiveButton(R.string.save, (d, w) -> {
                    String merchant = merchantInput.getText().toString().trim();
                    long minor = parseAmountToMinor(amountInput.getText().toString());
                    saveExpense(imagePath, merchant, minor, "USD");
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private static long parseAmountToMinor(String raw) {
        try {
            double major = Double.parseDouble(raw.trim());
            return Math.round(major * 100.0);
        } catch (Exception e) {
            return 0L;
        }
    }

    // ---------------------------------------------------------------------
    //  Menu / cleanup
    // ---------------------------------------------------------------------

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_clear_all) {
            confirmClearAll();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void confirmClearAll() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.clear_all_title)
                .setMessage(R.string.clear_all_message)
                .setPositiveButton(R.string.delete, (d, w) -> io.execute(() -> {
                    // Full local cleanup: rows, images and encryption key.
                    repo.deleteAll(getApplicationContext());
                    SecureLog.i("Local data cleared by user");
                    runOnUiThread(() -> {
                        adapter.clear();
                        emptyView.setVisibility(View.VISIBLE);
                    });
                }))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
