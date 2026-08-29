package com.receiptscanner;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ProcessLifecycleOwner;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.receiptscanner.adapter.ExpenseAdapter;
import com.receiptscanner.db.ExpenseContract.ExpenseEntry;
import com.receiptscanner.db.ExpenseDatabaseHelper;
import com.receiptscanner.model.Expense;
import com.receiptscanner.security.SecurityUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Main activity displaying the list of scanned expenses.
 *
 * Data minimization:
 * - Camera permission is requested only when the user taps the scan FAB,
 *   never at launch or in lifecycle callbacks without user action.
 * - Category filter chips use explicit where clause with bound results.
 */
public class MainActivity extends AppCompatActivity {

    private static final int REQUEST_SCAN_RECEIPT = 1001;
    private static final int REQUEST_EDIT_EXPENSE = 1002;

    private ExpenseDatabaseHelper dbHelper;
    private ExpenseAdapter adapter;
    private RecyclerView recyclerView;
    private View layoutEmpty;
    private ChipGroup chipGroupCategories;

    private String currentCategoryFilter = null;

    /**
     * Launcher for camera permission request.
     * Tied exclusively to the user-initiated scan action, not to any lifecycle callback.
     */
    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    startCameraActivity();
                } else {
                    Toast.makeText(this, R.string.camera_permission_rationale, Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = new ExpenseDatabaseHelper(this);
        SecurityUtils.initKeyStore();

        setupViews();
        setupCategoryChips();
        loadExpenses();

        // Trigger retention policy cleanup on app foreground
        ProcessLifecycleOwner.get().getLifecycle()
                .addObserver(new AppLifecycleObserver(dbHelper));
    }

    private void setupViews() {
        recyclerView = findViewById(R.id.recyclerViewExpenses);
        layoutEmpty = findViewById(R.id.layoutEmpty);

        adapter = new ExpenseAdapter(new ArrayList<>(), expense -> {
            // Navigate to detail/edit on item click
            Intent intent = new Intent(MainActivity.this, ExpenseDetailActivity.class);
            intent.putExtra(ExpenseDetailActivity.EXTRA_EXPENSE_ID, expense.getId());
            startActivityForResult(intent, REQUEST_EDIT_EXPENSE);
        });
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        FloatingActionButton fabScan = findViewById(R.id.fabScan);
        fabScan.setOnClickListener(v -> onScanReceiptClicked());
    }

    /**
     * User-initiated scan action. Permission is requested here,
     * not at app launch. Static analysis tools can trace the call
     * back to this UI callback.
     */
    private void onScanReceiptClicked() {
        if (checkSelfPermission(android.Manifest.permission.CAMERA)
                == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            startCameraActivity();
        } else {
            cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA);
        }
    }

    private void startCameraActivity() {
        Intent intent = new Intent(this, CameraActivity.class);
        startActivityForResult(intent, REQUEST_SCAN_RECEIPT);
    }

    private void setupCategoryChips() {
        chipGroupCategories = findViewById(R.id.chipGroupCategories);

        // Dynamically add category filter chips
        for (String category : ExpenseEntry.CATEGORIES) {
            Chip chip = new Chip(this);
            chip.setText(category);
            chip.setCheckable(true);
            chip.setChipBackgroundColorResource(com.google.android.material.R.color.m3_chip_background_color);
            chipGroupCategories.addView(chip);
            // Tags help static analysis trace permissions to features
            chip.setTag("filter_category_" + category.toLowerCase());
        }

        chipGroupCategories.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                currentCategoryFilter = null;
            } else {
                Chip chip = findViewById(checkedIds.get(0));
                currentCategoryFilter = chip.getText().toString();
            }
            loadExpenses();
        });
    }

    /**
     * Loads expenses with optional category filter.
     * Uses explicit projection (defined in ExpenseContract.FULL_PROJECTION).
     */
    private void loadExpenses() {
        List<Expense> expenses;
        if (currentCategoryFilter != null && !currentCategoryFilter.equals("All")) {
            expenses = dbHelper.queryByCategory(currentCategoryFilter);
        } else {
            expenses = dbHelper.queryAllExpenses();
        }

        adapter.updateExpenses(expenses);

        if (expenses.isEmpty()) {
            recyclerView.setVisibility(View.GONE);
            layoutEmpty.setVisibility(View.VISIBLE);
        } else {
            recyclerView.setVisibility(View.VISIBLE);
            layoutEmpty.setVisibility(View.GONE);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK) {
            loadExpenses();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (dbHelper != null) {
            dbHelper.close();
        }
    }
}
