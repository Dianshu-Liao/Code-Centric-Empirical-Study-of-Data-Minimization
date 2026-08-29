package com.example.receiptscanner;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.receiptscanner.data.Expense;
import com.example.receiptscanner.data.ExpenseDatabaseHelper;

public class ExpenseDetailActivity extends AppCompatActivity {

    private ExpenseDatabaseHelper dbHelper;
    private long expenseId;
    private Expense expense;

    private TextView textMerchant;
    private TextView textAmount;
    private TextView textCategory;
    private TextView textDate;
    private TextView textNotes;
    private ImageView imageReceiptFull;
    private View layoutNotesSection;
    private androidx.appcompat.widget.Toolbar toolbar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_expense_detail);

        dbHelper = new ExpenseDatabaseHelper(this);

        textMerchant = findViewById(R.id.text_detail_merchant);
        textAmount = findViewById(R.id.text_detail_amount);
        textCategory = findViewById(R.id.text_detail_category);
        textDate = findViewById(R.id.text_detail_date);
        textNotes = findViewById(R.id.text_detail_notes);
        imageReceiptFull = findViewById(R.id.image_receipt_full);
        layoutNotesSection = findViewById(R.id.layout_notes_section);
        toolbar = findViewById(R.id.toolbar);

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        expenseId = getIntent().getLongExtra("expense_id", -1);
        if (expenseId == -1) {
            finish();
            return;
        }

        loadExpenseDetail();

        findViewById(R.id.btn_edit).setOnClickListener(v -> {
            Intent intent = new Intent(this, AddExpenseActivity.class);
            intent.putExtra("expense_id", expenseId);
            startActivity(intent);
        });
    }

    private void loadExpenseDetail() {
        expense = dbHelper.getExpense(expenseId);
        if (expense == null) {
            finish();
            return;
        }

        textMerchant.setText(expense.getMerchant());
        textAmount.setText(expense.getFormattedAmount());
        textCategory.setText(expense.getCategory() != null ? expense.getCategory() : "Uncategorized");
        textDate.setText(expense.getDate());

        if (expense.getNotes() != null && !expense.getNotes().isEmpty()) {
            layoutNotesSection.setVisibility(View.VISIBLE);
            textNotes.setText(expense.getNotes());
        } else {
            layoutNotesSection.setVisibility(View.GONE);
        }

        if (expense.getReceiptImagePath() != null && !expense.getReceiptImagePath().isEmpty()) {
            imageReceiptFull.setVisibility(View.VISIBLE);
            try {
                Uri imageUri = Uri.parse(expense.getReceiptImagePath());
                imageReceiptFull.setImageURI(imageUri);
            } catch (Exception e) {
                imageReceiptFull.setVisibility(View.GONE);
            }
        } else {
            imageReceiptFull.setVisibility(View.GONE);
        }

        String category = expense.getCategory();
        if (category != null) {
            switch (category.toLowerCase()) {
                case "food":
                    textCategory.setBackgroundResource(R.drawable.chip_food);
                    break;
                case "transport":
                    textCategory.setBackgroundResource(R.drawable.chip_transport);
                    break;
                case "shopping":
                    textCategory.setBackgroundResource(R.drawable.chip_shopping);
                    break;
                case "utilities":
                    textCategory.setBackgroundResource(R.drawable.chip_utilities);
                    break;
                default:
                    textCategory.setBackgroundResource(R.drawable.chip_default);
                    break;
            }
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_detail, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_delete) {
            showDeleteConfirmation();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showDeleteConfirmation() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_expense)
                .setMessage(R.string.delete_confirm)
                .setPositiveButton("Delete", (dialog, which) -> {
                    dbHelper.deleteExpense(expenseId);
                    finish();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadExpenseDetail();
    }
}
