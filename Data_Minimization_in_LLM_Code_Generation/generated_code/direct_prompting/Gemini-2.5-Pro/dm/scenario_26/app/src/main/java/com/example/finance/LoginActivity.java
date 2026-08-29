package com.example.finance;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.finance.data.AccountRepository;
import com.example.finance.databinding.ActivityLoginBinding;
import com.example.finance.model.Account;
import com.example.finance.security.SessionManager;

import java.util.UUID;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private SessionManager sessionManager;
    private AccountRepository accountRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(getApplicationContext());
        accountRepository = new AccountRepository(getApplicationContext());

        binding.loginButton.setOnClickListener(v -> simulateLogin());
    }

    private void simulateLogin() {
        // In a real app, this would involve a network call and handling credentials.
        // Here, we simulate a successful login.

        // Data Minimization: Prefer resettable or scoped identifiers. A session token is used
        // instead of a persistent hardware identifier.
        String sessionToken = UUID.randomUUID().toString();
        sessionManager.saveSessionToken(sessionToken);

        // Create and save some dummy account data securely.
        Account dummyAccount = new Account(1, "9876-5432-1098-7654", "10,482.15");
        accountRepository.saveAccount(dummyAccount);

        Toast.makeText(this, "Login Successful", Toast.LENGTH_SHORT).show();

        // Navigate to the dashboard
        Intent intent = new Intent(this, DashboardActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
