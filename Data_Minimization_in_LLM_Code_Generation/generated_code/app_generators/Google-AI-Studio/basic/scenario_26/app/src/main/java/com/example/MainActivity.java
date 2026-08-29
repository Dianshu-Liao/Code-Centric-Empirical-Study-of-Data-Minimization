package com.example;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.text.NumberFormat;
import java.util.Locale;

public class MainActivity extends ComponentActivity {

    private FinanceViewModel financeViewModel;
    private TextView tvTotalBalance;
    private TextView tvSessionInfo;
    private EditText etAccountName;
    private EditText etAccountType;
    private EditText etAccountBalance;
    private EditText etAccountNumber;
    private Button btnAddAccount;
    private Button btnSessionToggle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvTotalBalance = findViewById(R.id.tvTotalBalance);
        tvSessionInfo = findViewById(R.id.tvSessionInfo);
        etAccountName = findViewById(R.id.etAccountName);
        etAccountType = findViewById(R.id.etAccountType);
        etAccountBalance = findViewById(R.id.etAccountBalance);
        etAccountNumber = findViewById(R.id.etAccountNumber);
        btnAddAccount = findViewById(R.id.btnAddAccount);
        btnSessionToggle = findViewById(R.id.btnSessionToggle);

        RecyclerView recyclerView = findViewById(R.id.rvAccounts);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        AccountAdapter adapter = new AccountAdapter();
        recyclerView.setAdapter(adapter);

        financeViewModel = new ViewModelProvider(this).get(FinanceViewModel.class);

        financeViewModel.getAllAccounts().observe(this, accounts -> {
            adapter.setAccountList(accounts);
            double total = 0;
            if (accounts != null) {
                for (Account account : accounts) {
                    total += account.getBalance();
                }
            }
            NumberFormat format = NumberFormat.getCurrencyInstance(Locale.US);
            tvTotalBalance.setText(getString(R.string.total_balance_label, format.format(total)));
        });

        financeViewModel.getActiveSession().observe(this, session -> {
            if (session != null && session.isActive()) {
                tvSessionInfo.setText(getString(R.string.session_active_label, session.getUserId(), session.getUserRole()));
                btnSessionToggle.setText(R.string.btn_logout);
            } else {
                tvSessionInfo.setText(R.string.session_none_label);
                btnSessionToggle.setText(R.string.btn_login);
            }
        });

        btnAddAccount.setOnClickListener(v -> {
            String name = etAccountName.getText().toString().trim();
            String type = etAccountType.getText().toString().trim();
            String balanceStr = etAccountBalance.getText().toString().trim();
            String number = etAccountNumber.getText().toString().trim();

            if (name.isEmpty() || type.isEmpty() || balanceStr.isEmpty()) {
                Toast.makeText(this, R.string.fill_fields_toast, Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                double balance = Double.parseDouble(balanceStr);
                financeViewModel.addAccount(name, type, balance, "USD", number.isEmpty() ? "N/A" : number);
                etAccountName.setText("");
                etAccountType.setText("");
                etAccountBalance.setText("");
                etAccountNumber.setText("");
                Toast.makeText(this, R.string.account_added_toast, Toast.LENGTH_SHORT).show();
            } catch (NumberFormatException e) {
                Toast.makeText(this, R.string.invalid_balance_toast, Toast.LENGTH_SHORT).show();
            }
        });

        btnSessionToggle.setOnClickListener(v -> {
            LiveDataObserverHelper toggleSession = new LiveDataObserverHelper();
            toggleSession.handleToggle(financeViewModel, this);
        });
    }

    private static class LiveDataObserverHelper {
        void handleToggle(FinanceViewModel viewModel, MainActivity activity) {
            if (viewModel.getActiveSession().getValue() != null && viewModel.getActiveSession().getValue().isActive()) {
                viewModel.logout();
                Toast.makeText(activity, R.string.logged_out_toast, Toast.LENGTH_SHORT).show();
            } else {
                viewModel.createSession("user_finance_01", "ADMIN");
                Toast.makeText(activity, R.string.logged_in_toast, Toast.LENGTH_SHORT).show();
            }
        }
    }
}
