package com.example.financedashboard.ui;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.financedashboard.R;
import com.example.financedashboard.model.Account;

import java.util.List;
import java.util.Locale;

/**
 * RecyclerView adapter that renders each stored {@link Account} as a
 * card row on the dashboard.
 */
public class AccountAdapter extends RecyclerView.Adapter<AccountAdapter.AccountViewHolder> {

    private final List<Account> accounts;

    public AccountAdapter(List<Account> accounts) {
        this.accounts = accounts;
    }

    @NonNull
    @Override
    public AccountViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_account, parent, false);
        return new AccountViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AccountViewHolder holder, int position) {
        Account account = accounts.get(position);
        holder.name.setText(account.getName());
        holder.type.setText(account.getType());

        String balance = String.format(Locale.US, "%s %,.2f",
                account.getCurrency(), account.getBalance());
        holder.balance.setText(balance);
        holder.balance.setTextColor(account.getBalance() < 0
                ? Color.parseColor("#D32F2F") : Color.parseColor("#1B5E20"));
    }

    @Override
    public int getItemCount() {
        return accounts.size();
    }

    static class AccountViewHolder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView type;
        final TextView balance;

        AccountViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.text_account_name);
            type = itemView.findViewById(R.id.text_account_type);
            balance = itemView.findViewById(R.id.text_account_balance);
        }
    }
}
