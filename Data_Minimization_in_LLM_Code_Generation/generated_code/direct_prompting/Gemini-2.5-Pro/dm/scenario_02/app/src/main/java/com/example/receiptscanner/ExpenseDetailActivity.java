package com.example.receiptscanner;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.receiptscanner.db.ExpenseContract;
import com.example.receiptscanner.db.ExpenseDbHelper;

import java.text.DateFormat;
import java.text.NumberFormat;
import java.util.Date;
import java.util.Locale;

public class ExpenseDetailActivity extends AppCompatActivity {

    public static final String EXTRA_EXPENSE_ID = "extra_expense_id";

    private TextView titleTextView;
    private TextView amountTextView;
    private TextView dateTextView;
    private ImageView receiptImageView;
    private ExpenseDbHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_expense_detail);

        titleTextView = findViewById(R.id.detailTitleTextView);
        amountTextView = findViewById(R.id.detailAmountTextView);
        dateTextView = findViewById(R.id.detailDateTextView);
        receiptImageView = findViewById(R.id.detailReceiptImageView);

        dbHelper = new ExpenseDbHelper(this);

        long expenseId = getIntent().getLongExtra(EXTRA_EXPENSE_ID, -1);
        if (expenseId == -1) {
            Toast.makeText(this, "Error: Invalid expense ID.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        loadExpenseDetails(expenseId);
    }

    private void loadExpenseDetails(long expenseId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        // Define a projection that specifies all columns for the detail view.
        String[] projection = {
                ExpenseContract.ExpenseEntry._ID,
                ExpenseContract.ExpenseEntry.COLUMN_NAME_TITLE,
                ExpenseContract.ExpenseEntry.COLUMN_NAME_AMOUNT,
                ExpenseContract.ExpenseEntry.COLUMN_NAME_DATE,
                ExpenseContract.ExpenseEntry.COLUMN_NAME_IMAGE_URI
        };

        // Filter results WHERE "_id" = expenseId. This is a row-level predicate.
        String selection = ExpenseContract.ExpenseEntry._ID + " = ?";
        String[] selectionArgs = { String.valueOf(expenseId) };

        Cursor cursor = db.query(
                ExpenseContract.ExpenseEntry.TABLE_NAME,
                projection,
                selection,
                selectionArgs,
                null,
                null,
                null
        );

        try {
            if (cursor.moveToFirst()) {
                String title = cursor.getString(cursor.getColumnIndexOrThrow(ExpenseContract.ExpenseEntry.COLUMN_NAME_TITLE));
                double amount = cursor.getDouble(cursor.getColumnIndexOrThrow(ExpenseContract.ExpenseEntry.COLUMN_NAME_AMOUNT));
                long dateMillis = cursor.getLong(cursor.getColumnIndexOrThrow(ExpenseContract.ExpenseEntry.COLUMN_NAME_DATE));
                String imageUriString = cursor.getString(cursor.getColumnIndexOrThrow(ExpenseContract.ExpenseEntry.COLUMN_NAME_IMAGE_URI));

                titleTextView.setText(title);

                NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(Locale.getDefault());
                amountTextView.setText(currencyFormat.format(amount));

                Date date = new Date(dateMillis);
                DateFormat dateTimeFormat = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault());
                dateTextView.setText(dateTimeFormat.format(date));

                if (imageUriString != null) {
                    receiptImageView.setImageURI(Uri.parse(imageUriString));
                }
            } else {
                Toast.makeText(this, "Expense not found.", Toast.LENGTH_SHORT).show();
                finish();
            }
        } finally {
            cursor.close();
        }
    }

    @Override
    protected void onDestroy() {
        dbHelper.close();
        super.onDestroy();
    }
}
