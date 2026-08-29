package com.example.receiptscanner;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Home screen: shows the running total and the list of saved expenses.
 * A floating action button opens the capture / add screen.
 */
public class MainActivity extends AppCompatActivity
        implements ExpenseAdapter.OnExpenseClickListener {

    private ExpenseDbHelper dbHelper;
    private ExpenseAdapter adapter;
    private final List<Expense> expenses = new ArrayList<>();

    private TextView totalText;
    private View emptyView;
    private RecyclerView recyclerView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = new ExpenseDbHelper(this);

        totalText = findViewById(R.id.text_total);
        emptyView = findViewById(R.id.empty_view);
        recyclerView = findViewById(R.id.recycler_expenses);

        adapter = new ExpenseAdapter(expenses, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        FloatingActionButton fab = findViewById(R.id.fab_add);
        fab.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, AddExpenseActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshExpenses();
    }

    private void refreshExpenses() {
        expenses.clear();
        expenses.addAll(dbHelper.getAllExpenses());
        adapter.notifyDataSetChanged();

        double total = dbHelper.getTotalAmount();
        totalText.setText(String.format(Locale.getDefault(), "$%.2f", total));

        boolean isEmpty = expenses.isEmpty();
        emptyView.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
    }

    @Override
    public void onExpenseLongClick(@NonNull Expense expense) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_title)
                .setMessage(R.string.delete_message)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    dbHelper.deleteExpense(expense.getId());
                    refreshExpenses();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
