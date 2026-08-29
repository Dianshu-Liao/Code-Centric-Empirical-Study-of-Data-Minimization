package com.example.finance;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.finance.data.AccountRepository;
import com.example.finance.databinding.ActivityDashboardBinding;
import com.example.finance.security.SecurityManager;
import com.example.finance.security.SessionManager;

public class DashboardActivity extends AppCompatActivity implements SecurityManager.BiometricAuthCallback {

    private static final String TAG = "DashboardActivity";
    private ActivityDashboardBinding binding;
    private SessionManager sessionManager;
    private AccountRepository accountRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDashboardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(getApplicationContext());
        accountRepository = new AccountRepository(this);

        binding.accountDetailsTextView.setVisibility(View.GONE);

        // Data Minimization: Ensure each permission request is explicitly tied to a user-initiated feature.
        // The biometric prompt is only shown when the user clicks this button.
        binding.viewAccountButton.setOnClickListener(v -> {
            binding.accountDetailsTextView.setText("Authenticating...");
            binding.accountDetailsTextView.setVisibility(View.VISIBLE);
            accountRepository.getAccountDetails(this);
        });

        binding.logoutButton.setOnClickListener(v -> logout());
    }

    private void logout() {
        // Data Minimization: Trigger credential and session cleanup on logout.
        sessionManager.clearSession();
        accountRepository.deleteAllAccounts();

        Toast.makeText(this, "Logged Out", Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    public void onAuthSuccess(String decryptedData) {
        // Data Minimization: Avoid logging raw user input, credentials, or device identifiers.
        // We log a generic success message, not the decrypted data itself.
        if (BuildConfig.DEBUG) {
            Log.i(TAG, "Biometric authentication successful.");
        }
        String[] parts = decryptedData.split(":", 2);
        if (parts.length == 2) {
            String accountNumber = parts[0];
            String balance = parts[1];
            String displayText = String.format("Account Number: **** %s\nBalance: $%s",
                    accountNumber.substring(accountNumber.length() - 4), balance);
            binding.accountDetailsTextView.setText(displayText);
        } else {
            binding.accountDetailsTextView.setText("Failed to parse account data.");
        }
    }

    @Override
    public void onAuthError(String error) {
        if (BuildConfig.DEBUG) {
            Log.e(TAG, "Biometric authentication error: " + error);
        }
        binding.accountDetailsTextView.setText("Authentication Failed.");
        Toast.makeText(this, "Authentication Failed: " + error, Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Data Minimization: Cancel ongoing biometric sessions in lifecycle callbacks
        // to prevent stale authentication state. The BiometricPrompt handles this automatically
        // when the activity is paused, but it's a critical principle to be aware of.
    }
}
