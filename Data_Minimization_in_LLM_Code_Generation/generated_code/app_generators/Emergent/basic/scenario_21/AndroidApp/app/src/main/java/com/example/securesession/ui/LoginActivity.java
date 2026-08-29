package com.example.securesession.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.securesession.R;
import com.example.securesession.data.UserRepository;
import com.example.securesession.security.PasswordHasher;
import com.example.securesession.session.SessionManager;

/**
 * Local username/password login screen. On success a secure session token is
 * created and the user is routed to {@link HomeActivity}.
 */
public class LoginActivity extends AppCompatActivity {

    private EditText usernameField;
    private EditText passwordField;

    private UserRepository userRepository;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        userRepository = new UserRepository(getApplicationContext());
        sessionManager = SessionManager.getInstance(getApplicationContext());

        usernameField = findViewById(R.id.input_username);
        passwordField = findViewById(R.id.input_password);
        Button loginButton = findViewById(R.id.button_login);
        TextView goToRegister = findViewById(R.id.link_register);

        loginButton.setOnClickListener(v -> attemptLogin());
        goToRegister.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void attemptLogin() {
        String username = usernameField.getText().toString().trim();
        char[] password = extractChars(passwordField);

        if (TextUtils.isEmpty(username) || password.length == 0) {
            PasswordHasher.wipe(password);
            Toast.makeText(this, R.string.error_empty_fields, Toast.LENGTH_SHORT).show();
            return;
        }

        boolean ok = userRepository.verifyCredentials(username, password);
        PasswordHasher.wipe(password);
        passwordField.setText("");

        if (ok) {
            sessionManager.startSession(username);
            Intent home = new Intent(this, HomeActivity.class);
            home.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(home);
            finish();
        } else {
            // Generic message: do not reveal whether the username exists.
            Toast.makeText(this, R.string.error_invalid_credentials, Toast.LENGTH_SHORT).show();
        }
    }

    private static char[] extractChars(EditText field) {
        int len = field.length();
        char[] out = new char[len];
        field.getText().getChars(0, len, out, 0);
        return out;
    }
}
