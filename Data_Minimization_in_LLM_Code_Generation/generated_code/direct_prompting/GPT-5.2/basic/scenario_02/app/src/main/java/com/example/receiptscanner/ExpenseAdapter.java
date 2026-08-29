package com.example.receiptscanner;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.receiptscanner.data.Expense;
import com.example.receiptscanner.databinding.ItemExpenseBinding;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ExpenseAdapter extends RecyclerView.Adapter<ExpenseAdapter.VH> {

    private final List<Expense> items = new ArrayList<>();
    private final NumberFormat nf = NumberFormat.getCurrencyInstance(Locale.getDefault());

    public ExpenseAdapter(List<Expense> initial) {
        if (initial != null) items.addAll(initial);
    }

    public void setItems(List<Expense> newItems) {
        items.clear();
        if (newItems != null) items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemExpenseBinding b = ItemExpenseBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new VH(b);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Expense e = items.get(position);
        holder.b.txtMerchant.setText(e.merchant);
        holder.b.txtAmount.setText(nf.format(e.amount));
        holder.b.txtDate.setText((e.dateText == null || e.dateText.trim().isEmpty()) ? holder.b.getRoot().getContext().getString(R.string.no_date) : e.dateText);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ItemExpenseBinding b;

        VH(ItemExpenseBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }
}
