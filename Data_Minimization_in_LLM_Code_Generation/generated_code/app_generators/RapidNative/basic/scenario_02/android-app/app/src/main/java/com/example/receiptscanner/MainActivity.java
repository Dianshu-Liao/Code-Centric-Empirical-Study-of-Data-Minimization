package com.example.receiptscanner;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.receiptscanner.adapter.ExpenseAdapter;
import com.example.receiptscanner.data.Expense;
import com.example.receiptscanner.data.ExpenseDatabaseHelper;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

public class MainActivity extends AppCompatActivity
        implements ExpenseAdapter.OnExpenseClickListener {

    private ExpenseDatabaseHelper dbHelper;
    private ExpenseAdapter adapter;
    private RecyclerView recyclerView;
    private TextView textEmpty;
    private TextView textTotalSpent;

    private final ActivityResultLauncher<Intent> addExpenseLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == RESULT_OK) {
                            loadExpenses();
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = new ExpenseDatabaseHelper(this);

        recyclerView = findViewById(R.id.recycler_expenses);
        textEmpty = findViewById(R.id.text_empty);
        textTotalSpent = findViewById(R.id.text_total_spent);
        FloatingActionButton fabAdd = findViewById(R.id.fab_add);

        adapter = new ExpenseAdapter(this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        fabAdd.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddExpenseActivity.class);
            addExpenseLauncher.launch(intent);
        });

        loadExpenses();
    }

    private void loadExpenses() {
        List<Expense> expenses = dbHelper.getAllExpenses();
        adapter.setExpenses(expenses);

        double total = dbHelper.getTotalSpent();
        textTotalSpent.setText(String.format("$%.2f", total));

        if (expenses.isEmpty()) {
            textEmpty.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            textEmpty.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onExpenseClick(Expense expense) {
        Intent intent = new Intent(this, ExpenseDetailActivity.class);
        intent.putExtra("expense_id", expense.getId());
        startActivity(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadExpenses();
    }
}
