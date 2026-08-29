package com.example.receiptscanner;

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

/**
 * RecyclerView adapter that renders expense rows, each with a receipt thumbnail.
 */
public class ExpenseAdapter extends RecyclerView.Adapter<ExpenseAdapter.ExpenseViewHolder> {

    public interface OnExpenseClickListener {
        void onExpenseLongClick(Expense expense);
    }

    private final List<Expense> expenses;
    private final OnExpenseClickListener listener;

    public ExpenseAdapter(List<Expense> expenses, OnExpenseClickListener listener) {
        this.expenses = expenses;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ExpenseViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_expense, parent, false);
        return new ExpenseViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ExpenseViewHolder holder, int position) {
        Expense expense = expenses.get(position);

        holder.merchant.setText(
                expense.getMerchant() == null || expense.getMerchant().isEmpty()
                        ? holder.itemView.getContext().getString(R.string.unknown_merchant)
                        : expense.getMerchant());

        holder.amount.setText(String.format(Locale.getDefault(), "$%.2f", expense.getAmount()));
        holder.date.setText(expense.getDate());

        if (expense.getNote() != null && !expense.getNote().isEmpty()) {
            holder.note.setVisibility(View.VISIBLE);
            holder.note.setText(expense.getNote());
        } else {
            holder.note.setVisibility(View.GONE);
        }

        loadThumbnail(holder.thumbnail, expense.getImagePath());

        holder.itemView.setOnLongClickListener(v -> {
            if (listener != null) {
                listener.onExpenseLongClick(expense);
            }
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return expenses.size();
    }

    private void loadThumbnail(ImageView imageView, String path) {
        if (path == null || path.isEmpty() || !new File(path).exists()) {
            imageView.setImageResource(R.drawable.ic_receipt);
            return;
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = 4; // downscale to keep memory low for a thumbnail
        Bitmap bitmap = BitmapFactory.decodeFile(path, options);
        if (bitmap != null) {
            imageView.setImageBitmap(bitmap);
        } else {
            imageView.setImageResource(R.drawable.ic_receipt);
        }
    }

    static class ExpenseViewHolder extends RecyclerView.ViewHolder {
        final ImageView thumbnail;
        final TextView merchant;
        final TextView amount;
        final TextView date;
        final TextView note;

        ExpenseViewHolder(@NonNull View itemView) {
            super(itemView);
            thumbnail = itemView.findViewById(R.id.image_thumbnail);
            merchant = itemView.findViewById(R.id.text_merchant);
            amount = itemView.findViewById(R.id.text_amount);
            date = itemView.findViewById(R.id.text_date);
            note = itemView.findViewById(R.id.text_note);
        }
    }
}
