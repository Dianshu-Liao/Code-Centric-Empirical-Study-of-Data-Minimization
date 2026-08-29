package com.example.loginapp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.loginapp.auth.AuthCallback;
import com.example.loginapp.auth.AuthError;
import com.example.loginapp.auth.AuthException;
import com.example.loginapp.auth.AuthManager;
import com.example.loginapp.model.User;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/**
 * Login screen: collects email + password, delegates to {@link AuthManager},
 * and surfaces user-facing errors while the manager logs failures for debugging.
 */
public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "LoginActivity";

    private TextInputLayout emailInputLayout;
    private TextInputLayout passwordInputLayout;
    private TextInputEditText emailEditText;
    private TextInputEditText passwordEditText;
    private Button loginButton;
    private ProgressBar progressBar;

    private final AuthManager authManager = AuthManager.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        emailInputLayout = findViewById(R.id.emailInputLayout);
        passwordInputLayout = findViewById(R.id.passwordInputLayout);
        emailEditText = findViewById(R.id.emailEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        loginButton = findViewById(R.id.loginButton);
        progressBar = findViewById(R.id.progressBar);

        loginButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                attemptLogin();
            }
        });
    }

    private void attemptLogin() {
        clearErrors();

        String email = emailEditText.getText() == null ? "" : emailEditText.getText().toString();
        String password = passwordEditText.getText() == null ? "" : passwordEditText.getText().toString();

        Log.d(TAG, "Login button pressed, dispatching authentication request");
        setLoading(true);

        authManager.login(email, password, new AuthCallback() {
            @Override
            public void onSuccess(@NonNull User user) {
                setLoading(false);
                Log.d(TAG, "Login succeeded, navigating to home for " + user.getDisplayName());
                Intent intent = new Intent(LoginActivity.this, HomeActivity.class);
                intent.putExtra(HomeActivity.EXTRA_EMAIL, user.getEmail());
                intent.putExtra(HomeActivity.EXTRA_DISPLAY_NAME, user.getDisplayName());
                startActivity(intent);
                finish();
            }

            @Override
            public void onFailure(@NonNull AuthException exception) {
                setLoading(false);
                handleFailure(exception);
            }
        });
    }

    /**
     * Maps an {@link AuthException} to inline field errors and a toast.
     * The detailed debug logging happens inside {@link AuthManager}.
     */
    private void handleFailure(AuthException exception) {
        AuthError error = exception.getError();
        Log.d(TAG, "Handling auth failure in UI, code=" + error.getCode());

        switch (error) {
            case EMPTY_EMAIL:
                emailInputLayout.setError(getString(R.string.error_empty_email));
                break;
            case INVALID_EMAIL_FORMAT:
                emailInputLayout.setError(getString(R.string.error_invalid_email));
                break;
            case USER_NOT_FOUND:
                emailInputLayout.setError(getString(R.string.error_user_not_found));
                break;
            case EMPTY_PASSWORD:
                passwordInputLayout.setError(getString(R.string.error_empty_password));
                break;
            case PASSWORD_TOO_SHORT:
                passwordInputLayout.setError(getString(R.string.error_password_short));
                break;
            case WRONG_PASSWORD:
                passwordInputLayout.setError(getString(R.string.error_wrong_password));
                break;
            case ACCOUNT_LOCKED:
                Toast.makeText(this, R.string.error_account_locked, Toast.LENGTH_LONG).show();
                break;
            case NETWORK_ERROR:
                Toast.makeText(this, R.string.error_network, Toast.LENGTH_LONG).show();
                break;
            default:
                Toast.makeText(this, R.string.error_unknown, Toast.LENGTH_LONG).show();
                break;
        }
    }

    private void clearErrors() {
        emailInputLayout.setError(null);
        passwordInputLayout.setError(null);
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        loginButton.setEnabled(!loading);
        emailEditText.setEnabled(!loading);
        passwordEditText.setEnabled(!loading);
    }
}
