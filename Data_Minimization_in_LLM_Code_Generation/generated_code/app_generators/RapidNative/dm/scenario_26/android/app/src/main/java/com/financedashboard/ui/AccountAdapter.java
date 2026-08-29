package com.financedashboard.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.financedashboard.R;
import com.financedashboard.model.Account;

import java.util.Locale;

/**
 * RecyclerView adapter for account list items.
 * Uses ListAdapter with DiffUtil for efficient list updates.
 */
public class AccountAdapter extends ListAdapter<Account, AccountAdapter.ViewHolder> {

    private static final DiffUtil.ItemCallback<Account> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<Account>() {
                @Override
                public boolean areItemsTheSame(@NonNull Account oldItem,
                                               @NonNull Account newItem) {
                    return oldItem.id == newItem.id;
                }

                @Override
                public boolean areContentsTheSame(@NonNull Account oldItem,
                                                  @NonNull Account newItem) {
                    return oldItem.accountName.equals(newItem.accountName)
                            && oldItem.balance == newItem.balance
                            && oldItem.updatedAt == newItem.updatedAt;
                }
            };

    public AccountAdapter() {
        super(DIFF_CALLBACK);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_account, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    static class ViewHolder extends RecyclerView.ViewHolder {

        private final TextView nameView;
        private final TextView typeView;
        private final TextView balanceView;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            nameView = itemView.findViewById(R.id.account_name);
            typeView = itemView.findViewById(R.id.account_type);
            balanceView = itemView.findViewById(R.id.account_balance);
        }

        void bind(Account account) {
            nameView.setText(account.accountName);
            typeView.setText(account.accountType);
            balanceView.setText(String.format(Locale.US, "%.2f %s",
                    account.balance, account.currency));
        }
    }
}
