package com.example;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.util.List;
import java.util.Locale;

public class ExpenseAdapter extends RecyclerView.Adapter<ExpenseAdapter.ExpenseViewHolder> {

    public interface OnExpenseClickListener {
        void onExpenseClick(Expense expense);
    }

    private List<Expense> expenseList;
    private OnExpenseClickListener listener;

    public ExpenseAdapter(List<Expense> expenseList, OnExpenseClickListener listener) {
        this.expenseList = expenseList;
        this.listener = listener;
    }

    public void setExpenses(List<Expense> expenses) {
        this.expenseList = expenses;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ExpenseViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_expense, parent, false);
        return new ExpenseViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ExpenseViewHolder holder, int position) {
        Expense expense = expenseList.get(position);
        holder.bind(expense, listener);
    }

    @Override
    public int getItemCount() {
        return expenseList != null ? expenseList.size() : 0;
    }

    static class ExpenseViewHolder extends RecyclerView.ViewHolder {

        ImageView imgReceiptThumb;
        TextView txtMerchant;
        TextView txtCategory;
        TextView txtDate;
        TextView txtAmount;

        public ExpenseViewHolder(@NonNull View itemView) {
            super(itemView);
            imgReceiptThumb = itemView.findViewById(R.id.imgReceiptThumb);
            txtMerchant = itemView.findViewById(R.id.txtMerchant);
            txtCategory = itemView.findViewById(R.id.txtCategory);
            txtDate = itemView.findViewById(R.id.txtDate);
            txtAmount = itemView.findViewById(R.id.txtAmount);
        }

        public void bind(Expense expense, OnExpenseClickListener listener) {
            txtMerchant.setText(expense.getMerchant());
            txtCategory.setText(expense.getCategory() != null ? expense.getCategory() : "General");
            txtDate.setText(expense.getDate() != null ? expense.getDate() : "");
            txtAmount.setText(String.format(Locale.US, "$%.2f", expense.getAmount()));

            if (expense.getImagePath() != null && !expense.getImagePath().isEmpty()) {
                File imgFile = new File(expense.getImagePath());
                if (imgFile.exists()) {
                    BitmapFactory.Options options = new BitmapFactory.Options();
                    options.inSampleSize = 4;
                    Bitmap bitmap = BitmapFactory.decodeFile(imgFile.getAbsolutePath(), options);
                    imgReceiptThumb.setImageBitmap(bitmap);
                } else {
                    imgReceiptThumb.setImageResource(android.R.drawable.ic_menu_camera);
                }
            } else {
                imgReceiptThumb.setImageResource(android.R.drawable.ic_menu_camera);
            }

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onExpenseClick(expense);
                }
            });
        }
    }
}
