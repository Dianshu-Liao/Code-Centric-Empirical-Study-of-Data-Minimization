package com.example.receiptscanner;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.receiptscanner.data.Expense;
import com.example.receiptscanner.data.ExpenseDbHelper;
import com.example.receiptscanner.databinding.ActivityMainBinding;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private ExpenseDbHelper db;
    private ExpenseAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db = new ExpenseDbHelper(this);

        adapter = new ExpenseAdapter(new ArrayList<>());
        binding.recycler.setLayoutManager(new LinearLayoutManager(this));
        binding.recycler.setAdapter(adapter);

        binding.fabScan.setOnClickListener(v -> startActivity(new Intent(this, ScanActivity.class)));

        binding.btnClearAll.setOnClickListener(v -> {
            db.deleteAll();
            refresh();
        });

        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        List<Expense> items = db.getAll();
        adapter.setItems(items);

        double total = 0.0;
        for (Expense e : items) total += e.amount;

        NumberFormat nf = NumberFormat.getCurrencyInstance(Locale.getDefault());
        binding.txtTotal.setText(getString(R.string.total_format, nf.format(total)));

        binding.empty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        binding.recycler.setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);
    }
}
