package com.example;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.io.File;
import java.util.Locale;

public class ExpenseDetailActivity extends AppCompatActivity {

    public static final String EXTRA_EXPENSE_ID = "extra_expense_id";

    private ImageView imgDetailReceipt;
    private TextView txtDetailMerchant;
    private TextView txtDetailAmount;
    private TextView txtDetailCategory;
    private TextView txtDetailDate;
    private TextView txtDetailNotes;
    private Button btnDelete;

    private ExpenseDbHelper dbHelper;
    private long expenseId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_expense_detail);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Expense Details");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        dbHelper = new ExpenseDbHelper(this);

        imgDetailReceipt = findViewById(R.id.imgDetailReceipt);
        txtDetailMerchant = findViewById(R.id.txtDetailMerchant);
        txtDetailAmount = findViewById(R.id.txtDetailAmount);
        txtDetailCategory = findViewById(R.id.txtDetailCategory);
        txtDetailDate = findViewById(R.id.txtDetailDate);
        txtDetailNotes = findViewById(R.id.txtDetailNotes);
        btnDelete = findViewById(R.id.btnDelete);

        expenseId = getIntent().getLongExtra(EXTRA_EXPENSE_ID, -1);
        if (expenseId != -1) {
            loadExpenseDetails(expenseId);
        } else {
            Toast.makeText(this, "Expense record not found", Toast.LENGTH_SHORT).show();
            finish();
        }

        btnDelete.setOnClickListener(v -> confirmDelete());
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void loadExpenseDetails(long id) {
        Expense expense = dbHelper.getExpenseById(id);
        if (expense != null) {
            txtDetailMerchant.setText(expense.getMerchant());
            txtDetailAmount.setText(String.format(Locale.US, "$%.2f", expense.getAmount()));
            txtDetailCategory.setText(expense.getCategory() != null ? expense.getCategory() : "General");
            txtDetailDate.setText(expense.getDate() != null ? expense.getDate() : "");
            txtDetailNotes.setText(expense.getNotes() != null && !expense.getNotes().isEmpty() ? expense.getNotes() : "None");

            if (expense.getImagePath() != null && !expense.getImagePath().isEmpty()) {
                File imgFile = new File(expense.getImagePath());
                if (imgFile.exists()) {
                    Bitmap bitmap = BitmapFactory.decodeFile(imgFile.getAbsolutePath());
                    imgDetailReceipt.setImageBitmap(bitmap);
                } else {
                    imgDetailReceipt.setImageResource(android.R.drawable.ic_menu_camera);
                }
            } else {
                imgDetailReceipt.setImageResource(android.R.drawable.ic_menu_camera);
            }
        }
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("Delete Expense Record")
                .setMessage("Are you sure you want to delete this expense record?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    boolean deleted = dbHelper.deleteExpense(expenseId);
                    if (deleted) {
                        Toast.makeText(ExpenseDetailActivity.this, "Expense deleted", Toast.LENGTH_SHORT).show();
                        setResult(RESULT_OK);
                        finish();
                    } else {
                        Toast.makeText(ExpenseDetailActivity.this, "Failed to delete expense", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
