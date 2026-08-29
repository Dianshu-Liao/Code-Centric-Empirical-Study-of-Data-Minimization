package com.receiptscanner;

import android.app.DatePickerDialog;
import android.content.ContentValues;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.receiptscanner.db.ExpenseContract.ExpenseEntry;
import com.receiptscanner.db.ExpenseDatabaseHelper;
import com.receiptscanner.model.Expense;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class ExpenseDetailActivity extends AppCompatActivity {

    public static final String EXTRA_EXPENSE_ID = "expense_id";
    public static final String EXTRA_OCR_STORE_NAME = "ocr_store_name";
    public static final String EXTRA_OCR_AMOUNT_CENTS = "ocr_amount_cents";
    public static final String EXTRA_OCR_DATE = "ocr_date";

    private ExpenseDatabaseHelper dbHelper;
    private Expense existingExpense;

    private TextInputEditText editStoreName;
    private TextInputEditText editAmount;
    private TextInputEditText editDate;
    private TextInputEditText editNotes;
    private ChipGroup chipGroupCategory;
    private MaterialButton btnSave;
    private MaterialButton btnDelete;
    private Calendar selectedDate = Calendar.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_expense_detail);

        dbHelper = new ExpenseDatabaseHelper(this);

        setupViews();
        populateCategoryChips();

        long expenseId = getIntent().getLongExtra(EXTRA_EXPENSE_ID, -1);
        if (expenseId != -1) {
            loadExistingExpense(expenseId);
        } else {
            populateOcrData();
        }
    }

    private void setupViews() {
        editStoreName = findViewById(R.id.editStoreName);
        editAmount = findViewById(R.id.editAmount);
        editDate = findViewById(R.id.editDate);
        editNotes = findViewById(R.id.editNotes);
        chipGroupCategory = findViewById(R.id.chipGroupCategory);
        btnSave = findViewById(R.id.btnSave);
        btnDelete = findViewById(R.id.btnDelete);

        editDate.setOnClickListener(v -> showDatePicker());
        editDate.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) showDatePicker();
        });

        btnSave.setOnClickListener(v -> saveExpense());
        btnDelete.setOnClickListener(v -> confirmDelete());
    }

    private void populateCategoryChips() {
        for (String category : ExpenseEntry.CATEGORIES) {
            Chip chip = new Chip(this);
            chip.setText(category);
            chip.setCheckable(true);
            chipGroupCategory.addView(chip);
        }
        if (chipGroupCategory.getChildCount() > 0) {
            Chip lastChip = (Chip) chipGroupCategory.getChildAt(
                    chipGroupCategory.getChildCount() - 1);
            lastChip.setChecked(true);
        }
    }

    private void populateOcrData() {
        String storeName = getIntent().getStringExtra(EXTRA_OCR_STORE_NAME);
        long amountCents = getIntent().getLongExtra(EXTRA_OCR_AMOUNT_CENTS, 0);
        String date = getIntent().getStringExtra(EXTRA_OCR_DATE);

        if (!TextUtils.isEmpty(storeName)) {
            editStoreName.setText(storeName);
        }
        if (amountCents > 0) {
            editAmount.setText(String.format(Locale.US, "%.2f", amountCents / 100.0));
        }
        if (!TextUtils.isEmpty(date)) {
            editDate.setText(date);
        } else {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            editDate.setText(sdf.format(new Date()));
        }
    }

    private void loadExistingExpense(long expenseId) {
        existingExpense = dbHelper.queryById(expenseId);
        if (existingExpense != null) {
            editStoreName.setText(existingExpense.getStoreName());
            editAmount.setText(String.format(Locale.US, "%.2f",
                    existingExpense.getAmountCents() / 100.0));
            editDate.setText(existingExpense.getDate());
            editNotes.setText(existingExpense.getNotes());

            for (int i = 0; i < chipGroupCategory.getChildCount(); i++) {
                Chip chip = (Chip) chipGroupCategory.getChildAt(i);
                if (chip.getText().toString().equals(existingExpense.getCategory())) {
                    chip.setChecked(true);
                    break;
                }
            }
            btnDelete.setVisibility(View.VISIBLE);
        }
    }

    private void showDatePicker() {
        DatePickerDialog dialog = new DatePickerDialog(this,
                (view, year, month, dayOfMonth) -> {
                    selectedDate.set(year, month, dayOfMonth);
                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
                    editDate.setText(sdf.format(selectedDate.getTime()));
                },
                selectedDate.get(Calendar.YEAR),
                selectedDate.get(Calendar.MONTH),
                selectedDate.get(Calendar.DAY_OF_MONTH));
        dialog.show();
    }

    private void saveExpense() {
        String storeName = editStoreName.getText().toString().trim();
        String amountStr = editAmount.getText().toString().trim();
        String date = editDate.getText().toString().trim();
        String notes = editNotes.getText().toString().trim();

        if (TextUtils.isEmpty(storeName)) {
            editStoreName.setError("Store name is required");
            return;
        }
        if (TextUtils.isEmpty(amountStr)) {
            editAmount.setError("Amount is required");
            return;
        }
        if (TextUtils.isEmpty(date)) {
            editDate.setError("Date is required");
            return;
        }

        long amountCents;
        try {
            amountCents = Math.round(Double.parseDouble(amountStr) * 100);
        } catch (NumberFormatException e) {
            editAmount.setError("Invalid amount");
            return;
        }

        String category = getSelectedCategory();

        ContentValues values = Expense.toContentValues(
                storeName, amountCents, date, category, notes,
                ExpenseDatabaseHelper.DEFAULT_RETENTION_DAYS);

        if (existingExpense != null) {
            int updated = dbHelper.updateExpense(existingExpense.getId(), values);
            if (updated > 0) {
                setResult(RESULT_OK);
                finish();
            }
        } else {
            long id = dbHelper.insertExpense(values);
            if (id != -1) {
                setResult(RESULT_OK);
                finish();
            } else {
                Toast.makeText(this, "Failed to save expense", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private String getSelectedCategory() {
        int checkedId = chipGroupCategory.getCheckedChipId();
        if (checkedId != View.NO_ID) {
            Chip chip = findViewById(checkedId);
            return chip.getText().toString();
        }
        return "Other";
    }

    private void confirmDelete() {
        if (existingExpense == null) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_confirm)
                .setMessage("Delete expense from " + existingExpense.getStoreName() + "?")
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    dbHelper.deleteExpense(existingExpense.getId());
                    setResult(RESULT_OK);
                    finish();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (dbHelper != null) {
            dbHelper.close();
        }
    }
}
