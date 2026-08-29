package com.example.financedashboard;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.financedashboard.data.SessionManager;
import com.example.financedashboard.model.Account;
import com.example.financedashboard.model.Session;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;

public class MainActivity extends AppCompatActivity {

    private SessionManager sessionManager;

    private TextView tvStatus;
    private TextView tvUserId;
    private TextView tvUserName;
    private TextView tvEmail;
    private TextView tvBalance;
    private TextView tvSessionId;
    private TextView tvAuthToken;
    private TextView tvLoginTime;
    private Button btnLogin;
    private Button btnLogout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        sessionManager = new SessionManager(getApplicationContext());

        initializeViews();
        setupClickListeners();
        updateUI();
    }

    private void initializeViews() {
        tvStatus = findViewById(R.id.tvStatus);
        tvUserId = findViewById(R.id.tvUserId);
        tvUserName = findViewById(R.id.tvUserName);
        tvEmail = findViewById(R.id.tvEmail);
        tvBalance = findViewById(R.id.tvBalance);
        tvSessionId = findViewById(R.id.tvSessionId);
        tvAuthToken = findViewById(R.id.tvAuthToken);
        tvLoginTime = findViewById(R.id.tvLoginTime);
        btnLogin = findViewById(R.id.btnLogin);
        btnLogout = findViewById(R.id.btnLogout);
    }

    private void setupClickListeners() {
        btnLogin.setOnClickListener(v -> simulateLogin());
        btnLogout.setOnClickListener(v -> logout());
    }

    private void simulateLogin() {
        // Create dummy account and session data
        Account account = new Account(
                "USR12345",
                "Jane Doe",
                "jane.doe@example.com",
                15780.55
        );

        Session session = new Session(
                UUID.randomUUID().toString(),
                System.currentTimeMillis(),
                "jwt-token-" + UUID.randomUUID().toString().substring(0, 8)
        );

        // Save data
        sessionManager.saveAccount(account);
        sessionManager.saveSession(session);

        // Refresh the UI
        updateUI();
    }

    private void logout() {
        sessionManager.clearData();
        updateUI();
    }

    private void updateUI() {
        if (sessionManager.isLoggedIn()) {
            Account account = sessionManager.getAccount();
            Session session = sessionManager.getSession();

            tvStatus.setText(R.string.status_logged_in);
            tvStatus.setTextColor(getResources().getColor(android.R.color.holo_green_dark));

            tvUserId.setText(getString(R.string.user_id_format, account.getUserId()));
            tvUserName.setText(getString(R.string.user_name_format, account.getUserName()));
            tvEmail.setText(getString(R.string.email_format, account.getEmail()));

            NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(Locale.US);
            tvBalance.setText(getString(R.string.balance_format, currencyFormat.format(account.getAccountBalance())));

            tvSessionId.setText(getString(R.string.session_id_format, session.getSessionId()));
            tvAuthToken.setText(getString(R.string.auth_token_format, session.getAuthToken()));

            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
            tvLoginTime.setText(getString(R.string.login_time_format, dateFormat.format(new Date(session.getLoginTime()))));

            btnLogin.setVisibility(View.GONE);
            btnLogout.setVisibility(View.VISIBLE);
        } else {
            tvStatus.setText(R.string.status_logged_out);
            tvStatus.setTextColor(getResources().getColor(android.R.color.holo_red_dark));

            tvUserId.setText(getString(R.string.user_id_format, "N/A"));
            tvUserName.setText(getString(R.string.user_name_format, "N/A"));
            tvEmail.setText(getString(R.string.email_format, "N/A"));
            tvBalance.setText(getString(R.string.balance_format, "N/A"));
            tvSessionId.setText(getString(R.string.session_id_format, "N/A"));
            tvAuthToken.setText(getString(R.string.auth_token_format, "N/A"));
            tvLoginTime.setText(getString(R.string.login_time_format, "N/A"));

            btnLogin.setVisibility(View.VISIBLE);
            btnLogout.setVisibility(View.GONE);
        }
    }
}
