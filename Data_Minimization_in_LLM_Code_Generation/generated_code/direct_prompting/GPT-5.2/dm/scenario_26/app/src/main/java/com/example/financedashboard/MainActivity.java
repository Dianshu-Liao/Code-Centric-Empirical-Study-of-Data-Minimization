package com.example.financedashboard;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.financedashboard.data.Account;
import com.example.financedashboard.data.AccountRepository;
import com.example.financedashboard.data.Session;
import com.example.financedashboard.data.SessionRepository;
import com.example.financedashboard.security.SessionCrypto;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private EditText etDisplayName;
    private EditText etAccountAlias;
    private EditText etSessionToken;
    private TextView tvStatus;

    private AccountRepository accountRepo;
    private SessionRepository sessionRepo;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etDisplayName = findViewById(R.id.etDisplayName);
        etAccountAlias = findViewById(R.id.etAccountAlias);
        etSessionToken = findViewById(R.id.etSessionToken);
        tvStatus = findViewById(R.id.tvStatus);

        Button btnSaveAccount = findViewById(R.id.btnSaveAccount);
        Button btnCreateSession = findViewById(R.id.btnCreateSession);
        Button btnLoad = findViewById(R.id.btnLoad);
        Button btnLogout = findViewById(R.id.btnLogout);

        accountRepo = new AccountRepository(this);
        sessionRepo = new SessionRepository(this, new SessionCrypto());

        btnSaveAccount.setOnClickListener(v -> onSaveAccount());
        btnCreateSession.setOnClickListener(v -> onCreateSession());
        btnLoad.setOnClickListener(v -> onLoad());
        btnLogout.setOnClickListener(v -> onLogout());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                finish();
            }
        });

        onLoad();
    }

    private void onSaveAccount() {
        String displayName = safeTrim(etDisplayName.getText() != null ? etDisplayName.getText().toString() : "");
        String alias = safeTrim(etAccountAlias.getText() != null ? etAccountAlias.getText().toString() : "");

        if (TextUtils.isEmpty(displayName) || TextUtils.isEmpty(alias)) {
            setStatus("Enter display name and account alias.");
            return;
        }

        // Data minimization: store only a local alias and display name; no email/phone/address.
        Account account = new Account(displayName, alias);
        long id = accountRepo.upsertSingleAccount(account);
        setStatus("Account saved (id=" + id + ").");
        clearSensitiveInputs();
    }

    private void onCreateSession() {
        String token = safeTrim(etSessionToken.getText() != null ? etSessionToken.getText().toString() : "");
        if (TextUtils.isEmpty(token)) {
            setStatus("Enter a session token.");
            return;
        }

        // Data minimization: store only token + expiry; no device identifiers.
        // Short-lived session: 30 minutes.
        long now = System.currentTimeMillis();
        long expiresAt = now + (30L * 60L * 1000L);

        Session session = new Session(token, now, expiresAt);
        sessionRepo.saveSession(session);
        setStatus("Session stored (expires in 30 min).");
        clearSensitiveInputs();
    }

    private void onLoad() {
        accountRepo.purgeExpiredOrOrphanedData(); // currently no-op for accounts, kept for policy consistency
        sessionRepo.purgeExpiredSessions();

        List<Account> accounts = accountRepo.getAccountsLimited(1);
        Session session = sessionRepo.getSessionIfValid();

        StringBuilder sb = new StringBuilder();
        if (accounts.isEmpty()) {
            sb.append("Account: none\n");
        } else {
            Account a = accounts.get(0);
            sb.append("Account:\n");
            sb.append("  Display name: ").append(a.displayName).append("\n");
            sb.append("  Alias: ").append(a.accountAlias).append("\n");
        }

        if (session == null) {
            sb.append("Session: none/expired\n");
        } else {
            sb.append("Session:\n");
            sb.append("  Created: ").append(session.createdAtMillis).append("\n");
            sb.append("  Expires: ").append(session.expiresAtMillis).append("\n");
        }

        tvStatus.setText(sb.toString());
    }

    private void onLogout() {
        // Data minimization: cleanup on logout.
        sessionRepo.clearAllSessions();
        setStatus("Logged out. Session cleared.");
        clearSensitiveInputs();
        onLoad();
    }

    private void clearSensitiveInputs() {
        etSessionToken.setText("");
    }

    private void setStatus(String msg) {
        tvStatus.setText(msg);
    }

    private static String safeTrim(String s) {
        return s == null ? "" : s.trim();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // No biometric sessions used; nothing to cancel.
    }
}
