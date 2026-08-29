package com.example.financedashboard;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;

import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentActivity;

import com.example.financedashboard.auth.SessionManager;
import com.example.financedashboard.crypto.KeystoreHelper;
import com.example.financedashboard.data.AccountRepository;
import com.example.financedashboard.data.model.Account;
import com.example.financedashboard.util.AppIdentity;
import com.example.financedashboard.util.SecureLog;

import java.util.ArrayList;
import java.util.List;

/**
 * Displays locally stored accounts for the current session.
 * - Enforces session validity on resume.
 * - Logout performs a systematic cleanup across ALL local storage locations
 *   (session prefs, SQLite DB, scoped identifier) and invalidates keystore keys.
 */
public class DashboardActivity extends FragmentActivity {

    private static final String TAG = "DashboardActivity";

    private SessionManager sessionManager;
    private AccountRepository accountRepository;
    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        sessionManager = new SessionManager(this);
        accountRepository = new AccountRepository(this);

        ListView listView = findViewById(R.id.account_list);
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1,
                new ArrayList<String>());
        listView.setAdapter(adapter);

        Button addButton = findViewById(R.id.add_account_button);
        addButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Demo data; sensitive fields are encrypted at rest by the repository.
                accountRepository.addAccount("Checking", "1234567812349876", "$4,210.55");
                refresh();
            }
        });

        Button logoutButton = findViewById(R.id.logout_button);
        logoutButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                logout();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!sessionManager.isSessionValid()) {
            finish();
            return;
        }
        refresh();
    }

    private void refresh() {
        List<Account> accounts = accountRepository.getAccounts();
        List<String> rows = new ArrayList<>();
        for (Account a : accounts) {
            rows.add(a.getAccountName() + "  " + a.getMaskedNumber() + "   " + a.getBalance());
        }
        adapter.clear();
        adapter.addAll(rows);
        adapter.notifyDataSetChanged();
    }

    private void logout() {
        // Trigger credential/session cleanup across every local storage location.
        try {
            sessionManager.clear();
            accountRepository.wipeAll();
            AppIdentity.reset(this);
            KeystoreHelper.deleteKey(KeystoreHelper.SESSION_KEY_ALIAS);
            KeystoreHelper.deleteKey(KeystoreHelper.DATA_KEY_ALIAS);
        } catch (Exception e) {
            SecureLog.e(TAG, "Logout cleanup failed");
        }
        finish();
    }
}
