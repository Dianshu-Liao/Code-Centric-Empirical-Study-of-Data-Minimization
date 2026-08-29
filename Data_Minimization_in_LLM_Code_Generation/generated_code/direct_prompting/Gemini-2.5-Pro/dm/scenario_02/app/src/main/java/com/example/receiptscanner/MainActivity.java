package com.example.receiptscanner;

import android.annotation.SuppressLint;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.content.Intent;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.receiptscanner.adapter.ExpenseAdapter;
import com.example.receiptscanner.db.ExpenseContract;
import com.example.receiptscanner.db.ExpenseDbHelper;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private ExpenseDbHelper dbHelper;
    private RecyclerView recyclerView;
    private ExpenseAdapter adapter;
    private List<Expense> expenseList;
    private TextView emptyView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = new ExpenseDbHelper(this);
        recyclerView = findViewById(R.id.expensesRecyclerView);
        emptyView = findViewById(R.id.emptyView);
        FloatingActionButton fab = findViewById(R.id.fabAddExpense);

        fab.setOnClickListener(view -> {
            Intent intent = new Intent(MainActivity.this, AddExpenseActivity.class);
            startActivity(intent);
        });

        expenseList = new ArrayList<>();
        adapter = new ExpenseAdapter(this, expenseList);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadExpenses();
    }

    @Override
    protected void onDestroy() {
        dbHelper.close();
        super.onDestroy();
    }

    @SuppressLint("NotifyDataSetChanged")
    private void loadExpenses() {
        expenseList.clear();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        // Define a projection that specifies which columns from the database
        // you will actually use after this query. This minimizes data access.
        String[] projection = {
                ExpenseContract.ExpenseEntry._ID,
                ExpenseContract.ExpenseEntry.COLUMN_NAME_TITLE,
                ExpenseContract.ExpenseEntry.COLUMN_NAME_AMOUNT,
                ExpenseContract.ExpenseEntry.COLUMN_NAME_DATE
        };

        // Query the database, ordering by date descending
        Cursor cursor = db.query(
                ExpenseContract.ExpenseEntry.TABLE_NAME,
                projection,
                null,
                null,
                null,
                null,
                ExpenseContract.ExpenseEntry.COLUMN_NAME_DATE + " DESC"
        );

        try {
            while (cursor.moveToNext()) {
                long id = cursor.getLong(cursor.getColumnIndexOrThrow(ExpenseContract.ExpenseEntry._ID));
                String title = cursor.getString(cursor.getColumnIndexOrThrow(ExpenseContract.ExpenseEntry.COLUMN_NAME_TITLE));
                double amount = cursor.getDouble(cursor.getColumnIndexOrThrow(ExpenseContract.ExpenseEntry.COLUMN_NAME_AMOUNT));
                long date = cursor.getLong(cursor.getColumnIndexOrThrow(ExpenseContract.ExpenseEntry.COLUMN_NAME_DATE));
                // Note: Image URI is not loaded here to save memory. It's loaded on demand in the detail view.
                expenseList.add(new Expense(id, title, amount, date, null));
            }
        } finally {
            cursor.close();
        }

        adapter.notifyDataSetChanged();

        if (expenseList.isEmpty()) {
            recyclerView.setVisibility(View.GONE);
            emptyView.setVisibility(View.VISIBLE);
        } else {
            recyclerView.setVisibility(View.VISIBLE);
            emptyView.setVisibility(View.GONE);
        }
    }
}
