package com.example.receiptscanner;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private EditText etMerchant;
    private EditText etAmount;
    private EditText etDate;
    private EditText etNote;
    private ProgressBar progressBar;

    private ExpenseDbHelper dbHelper;
    private ExpenseAdapter adapter;

    private final ActivityResultLauncher<Void> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), this::handleCapturedBitmap);

    private final ActivityResultLauncher<String> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    takePictureLauncher.launch(null);
                } else {
                    toast("Camera permission is required to scan receipts.");
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = new ExpenseDbHelper(this);
        adapter = new ExpenseAdapter();

        bindViews();
        setupList();
        setupButtons();
        loadExpenses();
    }

    private void bindViews() {
        etMerchant = findViewById(R.id.etMerchant);
        etAmount = findViewById(R.id.etAmount);
        etDate = findViewById(R.id.etDate);
        etNote = findViewById(R.id.etNote);
        progressBar = findViewById(R.id.progressBar);
    }

    private void setupList() {
        RecyclerView rvExpenses = findViewById(R.id.rvExpenses);
        rvExpenses.setLayoutManager(new LinearLayoutManager(this));
        rvExpenses.setAdapter(adapter);
    }

    private void setupButtons() {
        Button btnScan = findViewById(R.id.btnScanReceipt);
        Button btnSave = findViewById(R.id.btnSaveExpense);
        Button btnClear = findViewById(R.id.btnClearFields);

        btnScan.setOnClickListener(v -> requestCameraAndScan());
        btnSave.setOnClickListener(v -> saveCurrentExpense());
        btnClear.setOnClickListener(v -> clearInputs());
    }

    private void requestCameraAndScan() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            takePictureLauncher.launch(null);
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void handleCapturedBitmap(Bitmap bitmap) {
        if (bitmap == null) {
            toast("No image captured.");
            return;
        }

        setLoading(true);
        InputImage image = InputImage.fromBitmap(bitmap, 0);
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                .process(image)
                .addOnSuccessListener(this::handleRecognizedText)
                .addOnFailureListener(e -> {
                    setLoading(false);
                    toast("OCR failed: " + e.getMessage());
                });
    }

    private void handleRecognizedText(Text text) {
        setLoading(false);
        String recognized = text.getText();
        if (TextUtils.isEmpty(recognized)) {
            toast("No text detected in receipt.");
            return;
        }

        ExpenseRecord parsed = ReceiptParser.parse(recognized);
        etMerchant.setText(parsed.getMerchant());
        etAmount.setText(String.format(Locale.getDefault(), "%.2f", parsed.getAmount()));
        etDate.setText(parsed.getDateText());
        etNote.setText(parsed.getNote());
        toast("Receipt scanned. Verify details and save.");
    }

    private void saveCurrentExpense() {
        String merchant = etMerchant.getText().toString().trim();
        String amountText = etAmount.getText().toString().trim();
        String dateText = etDate.getText().toString().trim();
        String note = etNote.getText().toString().trim();

        if (merchant.isEmpty() || amountText.isEmpty() || dateText.isEmpty()) {
            toast("Merchant, amount, and date are required.");
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountText);
        } catch (NumberFormatException e) {
            toast("Amount must be a valid number.");
            return;
        }

        ExpenseRecord record = new ExpenseRecord(0, merchant, amount, dateText, note);
        long id = dbHelper.insertExpense(record);
        if (id <= 0) {
            toast("Failed to save expense.");
            return;
        }

        clearInputs();
        loadExpenses();
        toast("Expense saved locally.");
    }

    private void clearInputs() {
        etMerchant.setText("");
        etAmount.setText("");
        etDate.setText("");
        etNote.setText("");
    }

    private void loadExpenses() {
        List<ExpenseRecord> records = dbHelper.getAllExpenses();
        adapter.submitList(records);
    }

    private void setLoading(boolean isLoading) {
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
    }

    private void toast(@NonNull String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
