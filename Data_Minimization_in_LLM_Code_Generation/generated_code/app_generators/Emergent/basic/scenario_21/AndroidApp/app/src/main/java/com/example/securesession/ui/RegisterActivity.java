package com.example.securesession.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.securesession.R;
import com.example.securesession.data.UserRepository;
import com.example.securesession.security.PasswordHasher;
import com.example.securesession.session.SessionManager;

/**
 * Registration screen for creating a local account. Passwords are hashed with a
 * per-user salt and never stored in plaintext.
 */
public class RegisterActivity extends AppCompatActivity {

    private static final int MIN_PASSWORD_LENGTH = 8;

    private EditText usernameField;
    private EditText passwordField;
    private EditText confirmField;

    private UserRepository userRepository;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        userRepository = new UserRepository(getApplicationContext());
        sessionManager = SessionManager.getInstance(getApplicationContext());

        usernameField = findViewById(R.id.input_username);
        passwordField = findViewById(R.id.input_password);
        confirmField = findViewById(R.id.input_confirm);
        Button registerButton = findViewById(R.id.button_register);

        registerButton.setOnClickListener(v -> attemptRegister());
    }

    private void attemptRegister() {
        String username = usernameField.getText().toString().trim();
        char[] password = extractChars(passwordField);
        char[] confirm = extractChars(confirmField);

        try {
            if (TextUtils.isEmpty(username) || password.length == 0) {
                Toast.makeText(this, R.string.error_empty_fields, Toast.LENGTH_SHORT).show();
                return;
            }
            if (password.length < MIN_PASSWORD_LENGTH) {
                Toast.makeText(this, R.string.error_weak_password, Toast.LENGTH_SHORT).show();
                return;
            }
            if (!java.util.Arrays.equals(password, confirm)) {
                Toast.makeText(this, R.string.error_password_mismatch, Toast.LENGTH_SHORT).show();
                return;
            }

            boolean created = userRepository.register(username, password);
            if (!created) {
                Toast.makeText(this, R.string.error_user_exists, Toast.LENGTH_SHORT).show();
                return;
            }

            // Auto-login after successful registration.
            sessionManager.startSession(username);
            Intent home = new Intent(this, HomeActivity.class);
            home.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(home);
            finish();
        } finally {
            PasswordHasher.wipe(password);
            PasswordHasher.wipe(confirm);
            passwordField.setText("");
            confirmField.setText("");
        }
    }

    private static char[] extractChars(EditText field) {
        int len = field.length();
        char[] out = new char[len];
        field.getText().getChars(0, len, out, 0);
        return out;
    }
}
