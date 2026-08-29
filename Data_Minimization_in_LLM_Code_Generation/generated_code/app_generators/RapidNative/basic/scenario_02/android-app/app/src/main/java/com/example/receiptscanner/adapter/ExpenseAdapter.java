package com.example.receiptscanner.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.receiptscanner.R;
import com.example.receiptscanner.data.Expense;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ExpenseAdapter extends RecyclerView.Adapter<ExpenseAdapter.ViewHolder> {

    private List<Expense> expenses = new ArrayList<>();
    private final OnExpenseClickListener listener;

    public interface OnExpenseClickListener {
        void onExpenseClick(Expense expense);
    }

    public ExpenseAdapter(OnExpenseClickListener listener) {
        this.listener = listener;
    }

    public void setExpenses(List<Expense> expenses) {
        this.expenses = expenses;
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
        holder.bind(expenses.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return expenses.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final TextView merchantText;
        private final TextView amountText;
        private final TextView categoryText;
        private final TextView dateText;
        private final ImageView thumbnailImage;
        private final View categoryChip;

        ViewHolder(View itemView) {
            super(itemView);
            merchantText = itemView.findViewById(R.id.text_merchant);
            amountText = itemView.findViewById(R.id.text_amount);
            categoryText = itemView.findViewById(R.id.text_category);
            dateText = itemView.findViewById(R.id.text_date);
            thumbnailImage = itemView.findViewById(R.id.image_thumbnail);
            categoryChip = itemView.findViewById(R.id.chip_category);
        }

        void bind(Expense expense, OnExpenseClickListener listener) {
            merchantText.setText(expense.getMerchant());
            amountText.setText(expense.getFormattedAmount());
            categoryText.setText(expense.getCategory() != null ? expense.getCategory() : "Uncategorized");
            dateText.setText(formatDate(expense.getDate()));

            if (expense.getReceiptImagePath() != null && !expense.getReceiptImagePath().isEmpty()) {
                thumbnailImage.setVisibility(View.VISIBLE);
                thumbnailImage.setImageURI(android.net.Uri.parse(expense.getReceiptImagePath()));
            } else {
                thumbnailImage.setVisibility(View.GONE);
            }

            String category = expense.getCategory();
            if (category != null) {
                switch (category.toLowerCase()) {
                    case "food":
                        categoryChip.setBackgroundResource(R.drawable.chip_food);
                        break;
                    case "transport":
                        categoryChip.setBackgroundResource(R.drawable.chip_transport);
                        break;
                    case "shopping":
                        categoryChip.setBackgroundResource(R.drawable.chip_shopping);
                        break;
                    case "utilities":
                        categoryChip.setBackgroundResource(R.drawable.chip_utilities);
                        break;
                    default:
                        categoryChip.setBackgroundResource(R.drawable.chip_default);
                        break;
                }
            }

            itemView.setOnClickListener(v -> listener.onExpenseClick(expense));
        }

        private String formatDate(String dateStr) {
            try {
                SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
                SimpleDateFormat outputFormat = new SimpleDateFormat("MMM dd, yyyy", Locale.US);
                Date date = inputFormat.parse(dateStr);
                return date != null ? outputFormat.format(date) : dateStr;
            } catch (ParseException e) {
                return dateStr;
            }
        }
    }
}
