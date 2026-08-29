package com.example.financedashboard;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.financedashboard.data.AccountRepository;
import com.example.financedashboard.model.Account;
import com.example.financedashboard.model.User;
import com.example.financedashboard.session.SessionManager;
import com.example.financedashboard.ui.AccountAdapter;

import java.text.DateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Main finance dashboard. Reads the active session, loads the stored
 * account information for that user and renders a summary plus a list
 * of accounts.
 */
public class DashboardActivity extends AppCompatActivity {

    private AccountRepository repository;
    private SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        repository = new AccountRepository(this);
        session = new SessionManager(this);

        if (!session.isLoggedIn()) {
            redirectToLogin();
            return;
        }

        bindHeader();
        bindAccountList();

        Button logoutButton = findViewById(R.id.button_logout);
        logoutButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                session.logout();
                redirectToLogin();
            }
        });
    }

    private void bindHeader() {
        long userId = session.getUserId();
        User user = repository.getUserById(userId);

        TextView greeting = findViewById(R.id.text_greeting);
        TextView totalBalance = findViewById(R.id.text_total_balance);
        TextView sessionInfo = findViewById(R.id.text_session_info);

        String name = user != null ? user.getFullName() : session.getUsername();
        greeting.setText(getString(R.string.greeting_format, name));

        double total = repository.getTotalBalance(userId);
        totalBalance.setText(String.format(Locale.US, "$%,.2f", total));

        String loginTime = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                .format(new Date(session.getLoginTime()));
        String token = session.getSessionToken();
        String shortToken = token != null && token.length() >= 8
                ? token.substring(0, 8) : token;
        sessionInfo.setText(getString(R.string.session_info_format, shortToken, loginTime));
    }

    private void bindAccountList() {
        List<Account> accounts = repository.getAccountsForUser(session.getUserId());

        RecyclerView recyclerView = findViewById(R.id.recycler_accounts);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(new AccountAdapter(accounts));
    }

    private void redirectToLogin() {
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}
