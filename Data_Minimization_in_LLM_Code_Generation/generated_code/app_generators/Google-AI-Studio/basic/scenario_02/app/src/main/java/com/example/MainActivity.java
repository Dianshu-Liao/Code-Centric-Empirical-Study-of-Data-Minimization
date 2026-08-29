package com.example;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final int REQUEST_ADD_EXPENSE = 200;
    private static final int REQUEST_DETAIL_EXPENSE = 201;

    private TextView txtTotalAmount;
    private TextView txtReceiptCount;
    private EditText edtSearch;
    private Spinner spinnerFilterCategory;
    private RecyclerView recyclerViewExpenses;
    private LinearLayout layoutEmptyState;
    private FloatingActionButton fabScan;

    private ExpenseDbHelper dbHelper;
    private ExpenseAdapter adapter;
    private List<Expense> expenseList = new ArrayList<>();

    private final String[] FILTER_CATEGORIES = {
            "All Categories", "Grocery", "Dining", "Shopping", "Transport", "Gas & Fuel", "Utilities", "Health", "Entertainment", "Other"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Receipt Scanner");
        }

        dbHelper = new ExpenseDbHelper(this);

        txtTotalAmount = findViewById(R.id.txtTotalAmount);
        txtReceiptCount = findViewById(R.id.txtReceiptCount);
        edtSearch = findViewById(R.id.edtSearch);
        spinnerFilterCategory = findViewById(R.id.spinnerFilterCategory);
        recyclerViewExpenses = findViewById(R.id.recyclerViewExpenses);
        layoutEmptyState = findViewById(R.id.layoutEmptyState);
        fabScan = findViewById(R.id.fabScan);

        ArrayAdapter<String> filterAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, FILTER_CATEGORIES);
        spinnerFilterCategory.setAdapter(filterAdapter);

        recyclerViewExpenses.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ExpenseAdapter(expenseList, expense -> {
            Intent intent = new Intent(MainActivity.this, ExpenseDetailActivity.class);
            intent.putExtra(ExpenseDetailActivity.EXTRA_EXPENSE_ID, expense.getId());
            startActivityForResult(intent, REQUEST_DETAIL_EXPENSE);
        });
        recyclerViewExpenses.setAdapter(adapter);

        fabScan.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddExpenseActivity.class);
            startActivityForResult(intent, REQUEST_ADD_EXPENSE);
        });

        edtSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                loadExpenses();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        spinnerFilterCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                loadExpenses();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        loadExpenses();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadExpenses();
    }

    private void loadExpenses() {
        String searchQuery = edtSearch.getText().toString().trim();
        String selectedCategory = spinnerFilterCategory.getSelectedItem() != null ?
                spinnerFilterCategory.getSelectedItem().toString() : "All Categories";

        List<Expense> expenses = dbHelper.getAllExpenses(searchQuery, selectedCategory);
        adapter.setExpenses(expenses);

        double totalAmount = dbHelper.getTotalAmount();
        int totalCount = dbHelper.getExpenseCount();

        txtTotalAmount.setText(String.format(Locale.US, "$%.2f", totalAmount));
        txtReceiptCount.setText(String.format(Locale.US, "%d receipt%s scanned", totalCount, totalCount == 1 ? "" : "s"));

        if (expenses.isEmpty()) {
            layoutEmptyState.setVisibility(View.VISIBLE);
            recyclerViewExpenses.setVisibility(View.GONE);
        } else {
            layoutEmptyState.setVisibility(View.GONE);
            recyclerViewExpenses.setVisibility(View.VISIBLE);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK) {
            loadExpenses();
        }
    }
}
