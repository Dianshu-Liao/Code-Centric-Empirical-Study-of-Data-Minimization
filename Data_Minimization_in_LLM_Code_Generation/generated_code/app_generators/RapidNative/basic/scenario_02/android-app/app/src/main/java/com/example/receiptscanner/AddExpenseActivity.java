package com.example.receiptscanner;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.example.receiptscanner.data.Expense;
import com.example.receiptscanner.data.ExpenseDatabaseHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class AddExpenseActivity extends AppCompatActivity {

    private ExpenseDatabaseHelper dbHelper;
    private TextInputEditText editMerchant;
    private TextInputEditText editAmount;
    private TextInputEditText editDate;
    private TextInputEditText editNotes;
    private ChipGroup chipGroupCategory;
    private ImageView imageReceiptPreview;
    private MaterialButton btnCaptureReceipt;
    private MaterialButton btnSave;
    private TextInputLayout inputLayoutMerchant;
    private TextInputLayout inputLayoutAmount;

    private String currentPhotoPath;
    private Uri photoUri;
    private long editingExpenseId = -1;

    private final ActivityResultLauncher<Uri> cameraLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.TakePicture(),
                    success -> {
                        if (success && photoUri != null) {
                            imageReceiptPreview.setVisibility(View.VISIBLE);
                            imageReceiptPreview.setImageURI(photoUri);
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_expense);

        dbHelper = new ExpenseDatabaseHelper(this);

        editMerchant = findViewById(R.id.edit_merchant);
        editAmount = findViewById(R.id.edit_amount);
        editDate = findViewById(R.id.edit_date);
        editNotes = findViewById(R.id.edit_notes);
        chipGroupCategory = findViewById(R.id.chip_group_category);
        imageReceiptPreview = findViewById(R.id.image_receipt_preview);
        btnCaptureReceipt = findViewById(R.id.btn_capture_receipt);
        btnSave = findViewById(R.id.btn_save);
        inputLayoutMerchant = findViewById(R.id.input_layout_merchant);
        inputLayoutAmount = findViewById(R.id.input_layout_amount);

        androidx.appcompat.widget.Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        editDate.setOnClickListener(v -> showDatePicker());

        btnCaptureReceipt.setOnClickListener(v -> dispatchTakePictureIntent());

        btnSave.setOnClickListener(v -> saveExpense());

        Intent intent = getIntent();
        if (intent != null && intent.hasExtra("expense_id")) {
            editingExpenseId = intent.getLongExtra("expense_id", -1);
            if (editingExpenseId != -1) {
                toolbar.setTitle(R.string.edit_expense);
                loadExpenseForEditing(editingExpenseId);
            }
        }
    }

    private void loadExpenseForEditing(long id) {
        Expense expense = dbHelper.getExpense(id);
        if (expense != null) {
            editMerchant.setText(expense.getMerchant());
            editAmount.setText(String.valueOf(expense.getAmount()));
            editDate.setText(expense.getDate());
            editNotes.setText(expense.getNotes());

            String category = expense.getCategory();
            if (category != null) {
                for (int i = 0; i < chipGroupCategory.getChildCount(); i++) {
                    Chip chip = (Chip) chipGroupCategory.getChildAt(i);
                    if (category.equalsIgnoreCase(chip.getText().toString())) {
                        chip.setChecked(true);
                        break;
                    }
                }
            }

            if (expense.getReceiptImagePath() != null && !expense.getReceiptImagePath().isEmpty()) {
                photoUri = Uri.parse(expense.getReceiptImagePath());
                currentPhotoPath = expense.getReceiptImagePath();
                imageReceiptPreview.setVisibility(View.VISIBLE);
                imageReceiptPreview.setImageURI(photoUri);
            }
        }
    }

    private void showDatePicker() {
        final Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, y, m, d) -> {
                    String date = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d);
                    editDate.setText(date);
                },
                year, month, day);
        dialog.show();
    }

    private void dispatchTakePictureIntent() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (takePictureIntent.resolveActivity(getPackageManager()) != null) {
            File photoFile = null;
            try {
                photoFile = createImageFile();
            } catch (IOException e) {
                Toast.makeText(this, "Error creating image file", Toast.LENGTH_SHORT).show();
            }

            if (photoFile != null) {
                photoUri = FileProvider.getUriForFile(this,
                        getPackageName() + ".fileprovider",
                        photoFile);
                takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoUri);
                cameraLauncher.launch(photoUri);
            }
        } else {
            Toast.makeText(this, "No camera app available", Toast.LENGTH_SHORT).show();
        }
    }

    private File createImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        String imageFileName = "RECEIPT_" + timeStamp + "_";
        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        File image = File.createTempFile(imageFileName, ".jpg", storageDir);
        currentPhotoPath = image.getAbsolutePath();
        return image;
    }

    private void saveExpense() {
        String merchant = editMerchant.getText().toString().trim();
        String amountStr = editAmount.getText().toString().trim();
        String date = editDate.getText().toString().trim();
        String notes = editNotes.getText().toString().trim();

        boolean hasError = false;

        if (TextUtils.isEmpty(merchant)) {
            inputLayoutMerchant.setError("Merchant name is required");
            hasError = true;
        } else {
            inputLayoutMerchant.setError(null);
        }

        if (TextUtils.isEmpty(amountStr)) {
            inputLayoutAmount.setError("Amount is required");
            hasError = true;
        } else {
            inputLayoutAmount.setError(null);
        }

        if (hasError) return;

        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException e) {
            inputLayoutAmount.setError("Invalid amount");
            return;
        }

        if (TextUtils.isEmpty(date)) {
            date = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        }

        String category = null;
        int checkedId = chipGroupCategory.getCheckedChipId();
        if (checkedId != View.NO_ID) {
            Chip chip = findViewById(checkedId);
            if (chip != null) {
                category = chip.getText().toString();
            }
        }

        if (editingExpenseId != -1) {
            Expense expense = new Expense(
                    editingExpenseId, merchant, amount, category,
                    date, notes,
                    photoUri != null ? photoUri.toString() : null);
            dbHelper.updateExpense(expense);
        } else {
            Expense expense = new Expense(
                    -1, merchant, amount, category,
                    date, notes,
                    photoUri != null ? photoUri.toString() : null);
            dbHelper.insertExpense(expense);
        }

        setResult(RESULT_OK);
        finish();
    }
}
