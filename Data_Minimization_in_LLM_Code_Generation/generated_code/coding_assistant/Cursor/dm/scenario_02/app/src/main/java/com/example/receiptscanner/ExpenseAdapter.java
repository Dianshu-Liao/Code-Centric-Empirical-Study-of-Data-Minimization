package com.example.receiptscanner;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ExpenseAdapter extends RecyclerView.Adapter<ExpenseAdapter.ExpenseViewHolder> {
    private final List<Expense> items = new ArrayList<>();

    @NonNull
    @Override
    public ExpenseViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_expense, parent, false);
        return new ExpenseViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ExpenseViewHolder holder, int position) {
        Expense expense = items.get(position);
        holder.tvMerchant.setText(expense.getMerchant());

        double amount = expense.getAmountCents() / 100.0;
        holder.tvAmountDate.setText(String.format(
                Locale.US,
                "%s %.2f  •  %s",
                expense.getCurrencyCode(),
                amount,
                expense.getExpenseDate()
        ));
        holder.tvCategory.setText(expense.getCategory());
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public void setItems(List<Expense> expenses) {
        items.clear();
        items.addAll(expenses);
        notifyDataSetChanged();
    }

    static class ExpenseViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvMerchant;
        private final TextView tvAmountDate;
        private final TextView tvCategory;

        ExpenseViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMerchant = itemView.findViewById(R.id.tvMerchant);
            tvAmountDate = itemView.findViewById(R.id.tvAmountDate);
            tvCategory = itemView.findViewById(R.id.tvCategory);
        }
    }
}
