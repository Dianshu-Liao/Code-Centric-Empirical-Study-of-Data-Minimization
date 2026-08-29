package com.receiptscanner.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.receiptscanner.R;
import com.receiptscanner.model.Expense;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ExpenseAdapter extends RecyclerView.Adapter<ExpenseAdapter.ViewHolder> {

    private static final Map<String, String> CATEGORY_EMOJI = new HashMap<>();

    static {
        CATEGORY_EMOJI.put("Groceries", "\uD83D\uDED2");
        CATEGORY_EMOJI.put("Dining", "\uD83C\uDF7D\uFE0F");
        CATEGORY_EMOJI.put("Transport", "\uD83D\uDE97");
        CATEGORY_EMOJI.put("Shopping", "\uD83D\uDECD\uFE0F");
        CATEGORY_EMOJI.put("Entertainment", "\uD83C\uDFAC");
        CATEGORY_EMOJI.put("Healthcare", "\uD83C\uDFE5");
        CATEGORY_EMOJI.put("Utilities", "\uD83D\uDCA1");
        CATEGORY_EMOJI.put("Rent", "\uD83C\uDFE0");
        CATEGORY_EMOJI.put("Travel", "\u2708\uFE0F");
        CATEGORY_EMOJI.put("Other", "\uD83D\uDCC4");
    }

    public interface OnExpenseClickListener {
        void onExpenseClick(Expense expense);
    }

    private List<Expense> expenses;
    private final OnExpenseClickListener listener;

    public ExpenseAdapter(List<Expense> expenses, OnExpenseClickListener listener) {
        this.expenses = expenses;
        this.listener = listener;
    }

    public void updateExpenses(List<Expense> newExpenses) {
        this.expenses = newExpenses;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_expense, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Expense expense = expenses.get(position);
        holder.bind(expense, listener);
    }

    @Override
    public int getItemCount() {
        return expenses.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final TextView textCategoryIcon;
        private final TextView textStoreName;
        private final TextView textDate;
        private final TextView textAmount;
        private final TextView textCategory;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            textCategoryIcon = itemView.findViewById(R.id.textCategoryIcon);
            textStoreName = itemView.findViewById(R.id.textStoreName);
            textDate = itemView.findViewById(R.id.textDate);
            textAmount = itemView.findViewById(R.id.textAmount);
            textCategory = itemView.findViewById(R.id.textCategory);
        }

        void bind(Expense expense, OnExpenseClickListener listener) {
            textStoreName.setText(expense.getStoreName());
            textDate.setText(expense.getDate());
            textAmount.setText(expense.getFormattedAmount());
            textCategory.setText(expense.getCategory());

            String emoji = CATEGORY_EMOJI.get(expense.getCategory());
            textCategoryIcon.setText(emoji != null ? emoji : "\uD83D\uDCC4");

            itemView.setOnClickListener(v -> listener.onExpenseClick(expense));
        }
    }
}
