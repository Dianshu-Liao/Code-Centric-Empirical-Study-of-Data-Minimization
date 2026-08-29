package com.example.financedashboard.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.financedashboard.data.AccountRepository;
import com.example.financedashboard.model.Account;
import com.example.financedashboard.model.SessionData;
import com.example.financedashboard.session.SessionManager;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DashboardActivity extends AppCompatActivity {
    private SessionManager sessionManager;
    private AccountRepository accountRepository;
    private SessionData currentSession;

    private TextView userInfoView;
    private TextView sessionInfoView;
    private TextView totalBalanceView;
    private ArrayAdapter<String> accountAdapter;
    private List<String> accountRows;
    private EditText nameInput;
    private EditText typeInput;
    private EditText balanceInput;
    private EditText currencyInput;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);
        if (!sessionManager.isLoggedIn()) {
            backToLogin();
            return;
        }
        currentSession = sessionManager.getSession();
        accountRepository = new AccountRepository(this);

        setContentView(createContentView());
        refreshDashboard();
    }

    private View createContentView() {
        int padding = dp(16);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(padding, padding, padding, padding);

        TextView title = new TextView(this);
        title.setText("Finance Dashboard");
        title.setTextSize(24f);
        title.setGravity(Gravity.START);

        userInfoView = new TextView(this);
        sessionInfoView = new TextView(this);
        totalBalanceView = new TextView(this);

        nameInput = new EditText(this);
        nameInput.setHint("Account Name");
        typeInput = new EditText(this);
        typeInput.setHint("Type (Checking / Savings / Credit)");
        balanceInput = new EditText(this);
        balanceInput.setHint("Balance");
        balanceInput.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        currencyInput = new EditText(this);
        currencyInput.setHint("Currency (e.g. USD)");

        Button addButton = new Button(this);
        addButton.setText("Add Account");

        Button logoutButton = new Button(this);
        logoutButton.setText("Logout");

        accountRows = new ArrayList<>();
        accountAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, accountRows);
        ListView accountListView = new ListView(this);
        accountListView.setAdapter(accountAdapter);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.bottomMargin = dp(8);

        LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0
        );
        listParams.weight = 1f;
        listParams.topMargin = dp(10);
        listParams.bottomMargin = dp(10);

        root.addView(title, params);
        root.addView(userInfoView, params);
        root.addView(sessionInfoView, params);
        root.addView(totalBalanceView, params);
        root.addView(nameInput, params);
        root.addView(typeInput, params);
        root.addView(balanceInput, params);
        root.addView(currencyInput, params);
        root.addView(addButton, params);
        root.addView(accountListView, listParams);
        root.addView(logoutButton, params);

        addButton.setOnClickListener(v -> addAccount());
        logoutButton.setOnClickListener(v -> logout());
        accountListView.setOnItemLongClickListener((parent, view, position, id) -> {
            String row = accountRows.get(position);
            long accountId = extractIdFromRow(row);
            if (accountId > 0L) {
                accountRepository.deleteAccount(accountId);
                refreshDashboard();
                Toast.makeText(DashboardActivity.this, "Account removed", Toast.LENGTH_SHORT).show();
            }
            return true;
        });

        return root;
    }

    private void refreshDashboard() {
        String userId = currentSession.getUserId();
        userInfoView.setText("User: " + userId);

        Date loginDate = new Date(currentSession.getLoginTimestamp());
        String dateText = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(loginDate);
        sessionInfoView.setText("Session: " + currentSession.getSessionToken() + " | Login: " + dateText);

        double total = accountRepository.getTotalBalanceByOwner(userId);
        totalBalanceView.setText("Total Balance: " + formatMoney(total, "USD"));

        List<Account> accounts = accountRepository.getAccountsByOwner(userId);
        accountRows.clear();
        for (Account account : accounts) {
            String row = "#" + account.getId()
                    + "  " + account.getName()
                    + "  (" + account.getType() + ")"
                    + "  " + formatMoney(account.getBalance(), account.getCurrency());
            accountRows.add(row);
        }
        if (accountRows.isEmpty()) {
            accountRows.add("No accounts yet. Add one above.");
        }
        accountAdapter.notifyDataSetChanged();
    }

    private void addAccount() {
        String name = safeText(nameInput);
        String type = safeText(typeInput);
        String balanceText = safeText(balanceInput);
        String currency = safeText(currencyInput).toUpperCase(Locale.US);

        if (name.isEmpty() || type.isEmpty() || balanceText.isEmpty() || currency.isEmpty()) {
            Toast.makeText(this, "Fill all account fields", Toast.LENGTH_SHORT).show();
            return;
        }

        double balance;
        try {
            balance = Double.parseDouble(balanceText);
        } catch (NumberFormatException ex) {
            Toast.makeText(this, "Balance must be numeric", Toast.LENGTH_SHORT).show();
            return;
        }

        Account account = new Account(name, type, balance, currency);
        accountRepository.addAccount(currentSession.getUserId(), account);
        clearInputFields();
        refreshDashboard();
    }

    private void logout() {
        sessionManager.clearSession();
        backToLogin();
    }

    private void backToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void clearInputFields() {
        nameInput.setText("");
        typeInput.setText("");
        balanceInput.setText("");
        currencyInput.setText("");
    }

    private String safeText(EditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }

    private String formatMoney(double value, String currency) {
        DecimalFormat format = new DecimalFormat("#,##0.00");
        return currency + " " + format.format(value);
    }

    private long extractIdFromRow(String row) {
        if (row == null || !row.startsWith("#")) {
            return -1L;
        }
        int spaceIndex = row.indexOf(' ');
        if (spaceIndex < 0) {
            return -1L;
        }
        String idText = row.substring(1, spaceIndex).trim();
        try {
            return Long.parseLong(idText);
        } catch (NumberFormatException e) {
            return -1L;
        }
    }

    private int dp(int value) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(value * density);
    }
}
