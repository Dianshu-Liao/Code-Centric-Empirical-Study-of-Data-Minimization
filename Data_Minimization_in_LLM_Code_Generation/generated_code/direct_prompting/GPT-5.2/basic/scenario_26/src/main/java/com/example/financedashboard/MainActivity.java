package com.example.financedashboard;

import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.financedashboard.data.Account;
import com.example.financedashboard.data.AccountStore;
import com.example.financedashboard.data.Session;
import com.example.financedashboard.data.SessionStore;

import java.util.List;
import java.util.UUID;

public class MainActivity extends AppCompatActivity {

    private EditText etAccountId;
    private EditText etAccountName;
    private EditText etAccountEmail;
    private EditText etAccountCurrency;

    private EditText etSessionToken;
    private EditText etSessionDevice;
    private EditText etSessionExpiresAtEpoch;

    private TextView tvOutput;

    private AccountStore accountStore;
    private SessionStore sessionStore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        accountStore = new AccountStore(this);
        sessionStore = new SessionStore(this);

        setContentView(buildUi());
        refreshOutput();
    }

    private View buildUi() {
        int pad = (int) (16 * getResources().getDisplayMetrics().density);

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("Finance Dashboard Storage");
        title.setTextSize(20f);
        root.addView(title);

        // Account section
        TextView accHeader = new TextView(this);
        accHeader.setText("\nAccount");
        accHeader.setTextSize(16f);
        root.addView(accHeader);

        etAccountId = new EditText(this);
        etAccountId.setHint("Account ID (e.g., acc_123)");
        root.addView(etAccountId);

        etAccountName = new EditText(this);
        etAccountName.setHint("Name");
        root.addView(etAccountName);

        etAccountEmail = new EditText(this);
        etAccountEmail.setHint("Email");
        etAccountEmail.setInputType(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        root.addView(etAccountEmail);

        etAccountCurrency = new EditText(this);
        etAccountCurrency.setHint("Currency (e.g., USD)");
        root.addView(etAccountCurrency);

        LinearLayout accButtons = new LinearLayout(this);
        accButtons.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(accButtons);

        Button btnSaveAccount = new Button(this);
        btnSaveAccount.setText("Save Account");
        accButtons.addView(btnSaveAccount);

        Button btnLoadAccount = new Button(this);
        btnLoadAccount.setText("Load Account");
        accButtons.addView(btnLoadAccount);

        Button btnDeleteAccount = new Button(this);
        btnDeleteAccount.setText("Delete Account");
        accButtons.addView(btnDeleteAccount);

        btnSaveAccount.setOnClickListener(v -> {
            String id = etAccountId.getText().toString().trim();
            if (id.isEmpty()) id = "acc_" + UUID.randomUUID().toString().substring(0, 8);

            Account a = new Account(
                    id,
                    etAccountName.getText().toString().trim(),
                    etAccountEmail.getText().toString().trim(),
                    etAccountCurrency.getText().toString().trim()
            );
            accountStore.save(a);
            etAccountId.setText(a.getAccountId());
            refreshOutput();
        });

        btnLoadAccount.setOnClickListener(v -> {
            String id = etAccountId.getText().toString().trim();
            Account a = accountStore.get(id);
            if (a != null) {
                etAccountName.setText(a.getName());
                etAccountEmail.setText(a.getEmail());
                etAccountCurrency.setText(a.getCurrency());
            }
            refreshOutput();
        });

        btnDeleteAccount.setOnClickListener(v -> {
            String id = etAccountId.getText().toString().trim();
            if (!id.isEmpty()) {
                accountStore.delete(id);
            }
            refreshOutput();
        });

        // Session section
        TextView sessHeader = new TextView(this);
        sessHeader.setText("\nSession");
        sessHeader.setTextSize(16f);
        root.addView(sessHeader);

        etSessionToken = new EditText(this);
        etSessionToken.setHint("Session Token (leave empty to auto-generate)");
        root.addView(etSessionToken);

        etSessionDevice = new EditText(this);
        etSessionDevice.setHint("Device Name (e.g., Pixel 8)");
        root.addView(etSessionDevice);

        etSessionExpiresAtEpoch = new EditText(this);
        etSessionExpiresAtEpoch.setHint("Expires At (epoch millis, optional)");
        etSessionExpiresAtEpoch.setInputType(InputType.TYPE_CLASS_NUMBER);
        root.addView(etSessionExpiresAtEpoch);

        LinearLayout sessButtons = new LinearLayout(this);
        sessButtons.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(sessButtons);

        Button btnSaveSession = new Button(this);
        btnSaveSession.setText("Save Session");
        sessButtons.addView(btnSaveSession);

        Button btnLoadSession = new Button(this);
        btnLoadSession.setText("Load Session");
        sessButtons.addView(btnLoadSession);

        Button btnDeleteSession = new Button(this);
        btnDeleteSession.setText("Delete Session");
        sessButtons.addView(btnDeleteSession);

        btnSaveSession.setOnClickListener(v -> {
            String token = etSessionToken.getText().toString().trim();
            if (token.isEmpty()) token = "sess_" + UUID.randomUUID().toString().replace("-", "");

            long now = System.currentTimeMillis();
            long expiresAt = now + (24L * 60L * 60L * 1000L);
            String expiresStr = etSessionExpiresAtEpoch.getText().toString().trim();
            if (!expiresStr.isEmpty()) {
                try {
                    expiresAt = Long.parseLong(expiresStr);
                } catch (NumberFormatException ignored) {
                }
            }

            Session s = new Session(
                    token,
                    etSessionDevice.getText().toString().trim(),
                    now,
                    expiresAt
            );
            sessionStore.save(s);
            etSessionToken.setText(s.getToken());
            etSessionExpiresAtEpoch.setText(String.valueOf(s.getExpiresAtEpochMillis()));
            refreshOutput();
        });

        btnLoadSession.setOnClickListener(v -> {
            String token = etSessionToken.getText().toString().trim();
            Session s = sessionStore.get(token);
            if (s != null) {
                etSessionDevice.setText(s.getDeviceName());
                etSessionExpiresAtEpoch.setText(String.valueOf(s.getExpiresAtEpochMillis()));
            }
            refreshOutput();
        });

        btnDeleteSession.setOnClickListener(v -> {
            String token = etSessionToken.getText().toString().trim();
            if (!token.isEmpty()) {
                sessionStore.delete(token);
            }
            refreshOutput();
        });

        // Output
        TextView outHeader = new TextView(this);
        outHeader.setText("\nStored Data");
        outHeader.setTextSize(16f);
        root.addView(outHeader);

        Button btnRefresh = new Button(this);
        btnRefresh.setText("Refresh");
        root.addView(btnRefresh);
        btnRefresh.setOnClickListener(v -> refreshOutput());

        tvOutput = new TextView(this);
        tvOutput.setTextIsSelectable(true);
        root.addView(tvOutput);

        return scroll;
    }

    private void refreshOutput() {
        List<Account> accounts = accountStore.getAll();
        List<Session> sessions = sessionStore.getAll();

        StringBuilder sb = new StringBuilder();
        sb.append("Accounts (").append(accounts.size()).append(")\n");
        for (Account a : accounts) {
            sb.append("- ").append(a.getAccountId())
                    .append(" | ").append(nullToDash(a.getName()))
                    .append(" | ").append(nullToDash(a.getEmail()))
                    .append(" | ").append(nullToDash(a.getCurrency()))
                    .append("\n");
        }

        sb.append("\nSessions (").append(sessions.size()).append(")\n");
        for (Session s : sessions) {
            sb.append("- ").append(s.getToken())
                    .append(" | device=").append(nullToDash(s.getDeviceName()))
                    .append(" | created=").append(s.getCreatedAtEpochMillis())
                    .append(" | expires=").append(s.getExpiresAtEpochMillis())
                    .append(" | expired=").append(s.isExpired(System.currentTimeMillis()))
                    .append("\n");
        }

        tvOutput.setText(sb.toString());
    }

    private static String nullToDash(String s) {
        return (s == null || s.trim().isEmpty()) ? "-" : s.trim();
    }
}
