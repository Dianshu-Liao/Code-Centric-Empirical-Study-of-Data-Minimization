package com.financedashboard;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.widget.TextView;

import com.financedashboard.model.Account;
import com.financedashboard.ui.AccountAdapter;
import com.financedashboard.ui.DashboardViewModel;
import com.financedashboard.util.Logger;

import java.util.List;
import java.util.Locale;

/**
 * Main dashboard activity.
 *
 * Compliance highlights:
 * - No permission requests in onCreate/onResume — all permission
 *   requests are tied to user-triggered actions (biometric login button).
 * - Uses ViewModel + LiveData to scope database queries to the UI lifecycle.
 * - All data access goes through the DAO layer, which enforces
 *   column whitelisting and row-level predicates.
 */
public class MainActivity extends AppCompatActivity {

    private DashboardViewModel viewModel;
    private AccountAdapter accountAdapter;
    private TextView totalBalanceView;
    private TextView sessionStatusView;
    private RecyclerView accountsRecycler;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        totalBalanceView = findViewById(R.id.total_balance);
        sessionStatusView = findViewById(R.id.session_status);
        accountsRecycler = findViewById(R.id.accounts_recycler);

        accountAdapter = new AccountAdapter();
        accountsRecycler.setLayoutManager(new LinearLayoutManager(this));
        accountsRecycler.setAdapter(accountAdapter);

        viewModel = new ViewModelProvider(this,
                new DashboardViewModel.Factory(getApplication()))
                .get(DashboardViewModel.class);

        observeData();
        observeSession();
    }

    @Override
    protected void onResume() {
        super.onResume();
        viewModel.loadAccounts();
        viewModel.loadActiveSession();
    }

    private void observeData() {
        viewModel.getAccounts().observe(this, accounts -> {
            if (accounts != null) {
                accountAdapter.submitList(accounts);

                double total = 0.0;
                for (Account a : accounts) {
                    total += a.balance;
                }
                totalBalanceView.setText(
                        String.format(Locale.US, "$%.2f", total));
            }
        });

        viewModel.getError().observe(this, errorMsg -> {
            if (errorMsg != null) {
                Logger.w(Logger.TAG, "Dashboard error: " + errorMsg);
            }
        });
    }

    private void observeSession() {
        viewModel.getActiveSessionStatus().observe(this, status -> {
            sessionStatusView.setText(status);
        });
    }
}
