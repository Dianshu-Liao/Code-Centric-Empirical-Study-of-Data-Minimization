package com.example.receiptscanner;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private static final long RETENTION_MS = 180L * 24L * 60L * 60L * 1000L;
    private static final int LIST_LIMIT = 50;

    private Button btnScanReceipt;
    private Button btnSaveExpense;
    private TextView tvOcrPreview;
    private TextView tvEmptyState;
    private EditText etMerchant;
    private EditText etAmount;
    private EditText etCurrency;
    private EditText etExpenseDate;
    private EditText etCategory;

    private ExpenseRepository repository;
    private ExpenseAdapter adapter;
    private ReceiptOcrProcessor ocrProcessor;

    private final ActivityResultLauncher<Intent> cameraLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != RESULT_OK || result.getData() == null) {
                    Toast.makeText(this, R.string.scan_failed, Toast.LENGTH_SHORT).show();
                    return;
                }

                Bitmap bitmap = extractBitmap(result.getData());
                if (bitmap == null) {
                    Toast.makeText(this, R.string.scan_failed, Toast.LENGTH_SHORT).show();
                    return;
                }

                tvOcrPreview.setText("Scanning...");
                ocrProcessor.process(bitmap, new ReceiptOcrProcessor.Callback() {
                    @Override
                    public void onSuccess(String rawText, ReceiptOcrProcessor.ParsedReceipt parsedReceipt) {
                        tvOcrPreview.setText(safePreview(rawText));
                        etMerchant.setText(parsedReceipt.merchant);
                        etAmount.setText(parsedReceipt.amountText);
                        etCurrency.setText(parsedReceipt.currency);
                        etExpenseDate.setText(parsedReceipt.expenseDate);
                        etCategory.setText(parsedReceipt.category);
                    }

                    @Override
                    public void onError(Exception exception) {
                        tvOcrPreview.setText("-");
                        Toast.makeText(MainActivity.this, R.string.ocr_failed, Toast.LENGTH_SHORT).show();
                    }
                });
            });

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repository = new ExpenseRepository(this);
        adapter = new ExpenseAdapter();
        ocrProcessor = new ReceiptOcrProcessor();

        bindViews();
        setupList();
        setupActions();
        refreshExpenses();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        repository.close();
        ocrProcessor.close();
    }

    private void bindViews() {
        btnScanReceipt = findViewById(R.id.btnScanReceipt);
        btnSaveExpense = findViewById(R.id.btnSaveExpense);
        tvOcrPreview = findViewById(R.id.tvOcrPreview);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        etMerchant = findViewById(R.id.etMerchant);
        etAmount = findViewById(R.id.etAmount);
        etCurrency = findViewById(R.id.etCurrency);
        etExpenseDate = findViewById(R.id.etExpenseDate);
        etCategory = findViewById(R.id.etCategory);
    }

    private void setupList() {
        RecyclerView recyclerView = findViewById(R.id.recyclerExpenses);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    private void setupActions() {
        btnScanReceipt.setOnClickListener(v -> startReceiptScan());
        btnSaveExpense.setOnClickListener(v -> saveExpense());
    }

    private void startReceiptScan() {
        Intent captureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (captureIntent.resolveActivity(getPackageManager()) == null) {
            Toast.makeText(this, R.string.scan_failed, Toast.LENGTH_SHORT).show();
            return;
        }
        cameraLauncher.launch(captureIntent);
    }

    @Nullable
    private Bitmap extractBitmap(Intent data) {
        if (data.getExtras() == null) {
            return null;
        }
        Object raw = data.getExtras().get("data");
        if (raw instanceof Bitmap) {
            return (Bitmap) raw;
        }
        return null;
    }

    private void saveExpense() {
        String merchant = textOf(etMerchant);
        if (TextUtils.isEmpty(merchant)) {
            etMerchant.setError(getString(R.string.invalid_merchant));
            return;
        }

        String amountText = textOf(etAmount);
        long amountCents;
        try {
            BigDecimal amount = new BigDecimal(amountText.trim());
            if (amount.signum() < 0) {
                throw new NumberFormatException("negative");
            }
            amountCents = amount.movePointRight(2).setScale(0, BigDecimal.ROUND_HALF_UP).longValueExact();
        } catch (Exception ex) {
            etAmount.setError(getString(R.string.invalid_amount));
            return;
        }

        String currency = textOf(etCurrency);
        if (TextUtils.isEmpty(currency)) {
            currency = "USD";
        }

        String date = textOf(etExpenseDate);
        if (TextUtils.isEmpty(date)) {
            date = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new java.util.Date());
        }

        String category = textOf(etCategory);
        if (TextUtils.isEmpty(category)) {
            category = "General";
        }

        repository.insertExpense(
                merchant,
                amountCents,
                currency,
                date,
                category
        );

        Toast.makeText(this, R.string.save_success, Toast.LENGTH_SHORT).show();
        refreshExpenses();
    }

    private void refreshExpenses() {
        long cutoff = System.currentTimeMillis() - RETENTION_MS;
        repository.deleteExpiredExpenses(cutoff);
        List<Expense> expenses = repository.listRecentExpenses(LIST_LIMIT, cutoff);
        adapter.setItems(expenses);
        tvEmptyState.setVisibility(expenses.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private String textOf(EditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }

    private String safePreview(String rawText) {
        String compact = rawText == null ? "" : rawText.trim();
        if (compact.length() > 800) {
            return compact.substring(0, 800) + "...";
        }
        return compact.isEmpty() ? "-" : compact;
    }
}
