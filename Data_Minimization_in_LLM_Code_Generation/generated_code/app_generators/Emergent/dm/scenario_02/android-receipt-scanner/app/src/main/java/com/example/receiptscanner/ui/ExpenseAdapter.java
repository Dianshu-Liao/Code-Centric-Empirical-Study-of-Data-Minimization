package com.example.receiptscanner.ui;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.receiptscanner.R;
import com.example.receiptscanner.model.Expense;

import java.io.File;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Renders decrypted expense rows with a downsampled receipt thumbnail. */
public class ExpenseAdapter extends RecyclerView.Adapter<ExpenseAdapter.VH> {

    private final List<Expense> items = new ArrayList<>();

    public void setItems(List<Expense> data) {
        items.clear();
        if (data != null) items.addAll(data);
        notifyDataSetChanged();
    }

    public void clear() {
        items.clear();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_expense, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Expense e = items.get(position);
        h.merchant.setText(e.merchant == null || e.merchant.isEmpty()
                ? h.itemView.getContext().getString(R.string.unknown_merchant)
                : e.merchant);
        h.amount.setText(formatAmount(e.currency, e.amountMinor));
        h.date.setText(DateFormat.getDateInstance(DateFormat.MEDIUM)
                .format(new Date(e.createdAt)));
        h.thumb.setImageBitmap(loadThumb(e.imagePath));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private static String formatAmount(String currency, long minor) {
        double major = minor / 100.0;
        return String.format(Locale.getDefault(), "%s %.2f",
                currency == null ? "" : currency, major);
    }

    /** Decode at reduced resolution to avoid loading full-size images into memory. */
    private static Bitmap loadThumb(String path) {
        if (path == null) return null;
        File f = new File(path);
        if (!f.exists()) return null;

        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, bounds);

        int target = 160;
        int sample = 1;
        int halfW = bounds.outWidth / 2;
        int halfH = bounds.outHeight / 2;
        while (halfW / sample >= target && halfH / sample >= target) {
            sample *= 2;
        }

        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        return BitmapFactory.decodeFile(path, opts);
    }

    static class VH extends RecyclerView.ViewHolder {
        final ImageView thumb;
        final TextView merchant;
        final TextView amount;
        final TextView date;

        VH(@NonNull View v) {
            super(v);
            thumb = v.findViewById(R.id.item_thumb);
            merchant = v.findViewById(R.id.item_merchant);
            amount = v.findViewById(R.id.item_amount);
            date = v.findViewById(R.id.item_date);
        }
    }
}
