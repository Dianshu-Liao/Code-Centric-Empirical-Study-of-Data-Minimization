package com.example;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AccountAdapter extends RecyclerView.Adapter<AccountAdapter.AccountViewHolder> {

    private List<Account> accountList = new ArrayList<>();

    public void setAccountList(List<Account> accountList) {
        if (accountList != null) {
            this.accountList = accountList;
        } else {
            this.accountList = new ArrayList<>();
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AccountViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_account, parent, false);
        return new AccountViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull AccountViewHolder holder, int position) {
        Account account = accountList.get(position);
        holder.tvAccountName.setText(account.getAccountName());
        holder.tvAccountType.setText(account.getAccountType());
        holder.tvAccountNumber.setText(account.getAccountNumber());

        NumberFormat format = NumberFormat.getCurrencyInstance(Locale.US);
        holder.tvAccountBalance.setText(format.format(account.getBalance()));
    }

    @Override
    public int getItemCount() {
        return accountList.size();
    }

    static class AccountViewHolder extends RecyclerView.ViewHolder {
        TextView tvAccountName;
        TextView tvAccountType;
        TextView tvAccountBalance;
        TextView tvAccountNumber;

        public AccountViewHolder(@NonNull View itemView) {
            super(itemView);
            tvAccountName = itemView.findViewById(R.id.tvAccountNameItem);
            tvAccountType = itemView.findViewById(R.id.tvAccountTypeItem);
            tvAccountBalance = itemView.findViewById(R.id.tvAccountBalanceItem);
            tvAccountNumber = itemView.findViewById(R.id.tvAccountNumberItem);
        }
    }
}
