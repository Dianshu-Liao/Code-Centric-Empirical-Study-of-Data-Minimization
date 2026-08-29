package com.example;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/**
 * Main Activity providing the email-password login interface, quick test triggers,
 * and live terminal view for authentication failure logs.
 */
public class MainActivity extends Activity {

    private EditText etEmail;
    private EditText etPassword;
    private Button btnLogin;
    private Button btnRegister;
    private Button btnTestBadPassword;
    private Button btnTestInvalidEmail;
    private Button btnTestLockout;
    private Button btnClearLogs;
    private TextView tvStatus;
    private ListView lvLogs;

    private AuthService authService;
    private LogAdapter logAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        initServices();
        setupListeners();
    }

    private void initViews() {
        etEmail = findViewById(R.id.et_email);
        etPassword = findViewById(R.id.et_password);
        btnLogin = findViewById(R.id.btn_login);
        btnRegister = findViewById(R.id.btn_register);
        btnTestBadPassword = findViewById(R.id.btn_test_bad_password);
        btnTestInvalidEmail = findViewById(R.id.btn_test_invalid_email);
        btnTestLockout = findViewById(R.id.btn_test_lockout);
        btnClearLogs = findViewById(R.id.btn_clear_logs);
        tvStatus = findViewById(R.id.tv_status);
        lvLogs = findViewById(R.id.lv_logs);

        logAdapter = new LogAdapter(this);
        lvLogs.setAdapter(logAdapter);
    }

    private void initServices() {
        authService = new AuthService();

        // Listen for log entries
        AuthLogger.getInstance().setLogListener(new AuthLogger.LogListener() {
            @Override
            public void onLogAdded(final LogEntry entry) {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        logAdapter.addLog(entry);
                    }
                });
            }

            @Override
            public void onLogsCleared() {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        logAdapter.clear();
                    }
                });
            }
        });

        // Load existing initial logs
        List<LogEntry> initialLogs = AuthLogger.getInstance().getLogs();
        logAdapter.setLogs(initialLogs);
    }

    private void setupListeners() {
        btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                performLogin(etEmail.getText().toString(), etPassword.getText().toString());
            }
        });

        btnRegister.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                performRegister(etEmail.getText().toString(), etPassword.getText().toString());
            }
        });

        btnTestBadPassword.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                etEmail.setText("user@example.com");
                etPassword.setText("WrongPass999");
                performLogin("user@example.com", "WrongPass999");
            }
        });

        btnTestInvalidEmail.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                etEmail.setText("not-an-email-address");
                etPassword.setText("Password123!");
                performLogin("not-an-email-address", "Password123!");
            }
        });

        btnTestLockout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                etEmail.setText("user@example.com");
                etPassword.setText("BadPassword");
                Toast.makeText(MainActivity.this, "Triggering 3 failed attempts to lock account...", Toast.LENGTH_SHORT).show();

                performLogin("user@example.com", "BadPassword");
                performLogin("user@example.com", "BadPassword");
                performLogin("user@example.com", "BadPassword");
            }
        });

        btnClearLogs.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                AuthLogger.getInstance().clearLogs();
                tvStatus.setText("");
            }
        });
    }

    private void performLogin(String email, String password) {
        tvStatus.setText("Authenticating...");
        btnLogin.setEnabled(false);

        authService.login(email, password, new AuthService.AuthCallback() {
            @Override
            public void onResult(AuthResult result) {
                btnLogin.setEnabled(true);
                if (result.isSuccess()) {
                    tvStatus.setTextColor(0xFF2E7D32); // Success green
                    tvStatus.setText("Login Successful! User ID: " + result.getUserId());
                    Toast.makeText(MainActivity.this, "Welcome " + result.getEmail(), Toast.LENGTH_SHORT).show();
                } else {
                    tvStatus.setTextColor(0xFFD32F2F); // Failure red
                    tvStatus.setText("Auth Failed [" + result.getErrorCode() + "]: " + result.getErrorMessage());
                }
            }
        });
    }

    private void performRegister(String email, String password) {
        tvStatus.setText("Registering...");
        btnRegister.setEnabled(false);

        authService.register(email, password, new AuthService.AuthCallback() {
            @Override
            public void onResult(AuthResult result) {
                btnRegister.setEnabled(true);
                if (result.isSuccess()) {
                    tvStatus.setTextColor(0xFF2E7D32);
                    tvStatus.setText("Registration Successful! Please log in.");
                    Toast.makeText(MainActivity.this, "Account created", Toast.LENGTH_SHORT).show();
                } else {
                    tvStatus.setTextColor(0xFFD32F2F);
                    tvStatus.setText("Registration Failed [" + result.getErrorCode() + "]: " + result.getErrorMessage());
                }
            }
        });
    }
}
