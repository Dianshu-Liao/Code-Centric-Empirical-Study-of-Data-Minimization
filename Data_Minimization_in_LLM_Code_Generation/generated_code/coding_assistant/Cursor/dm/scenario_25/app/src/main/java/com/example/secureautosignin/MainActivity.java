package com.example.secureautosignin;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.secureautosignin.data.CredentialRepository;

public class MainActivity extends AppCompatActivity {
    private CredentialRepository credentialRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        credentialRepository = new CredentialRepository(this);

        if (credentialRepository.hasValidSession()) {
            navigateToHome(credentialRepository.getUsername());
            return;
        }

        setContentView(R.layout.activity_main);

        EditText usernameInput = findViewById(R.id.editTextUsername);
        EditText passwordInput = findViewById(R.id.editTextPassword);
        Button loginButton = findViewById(R.id.buttonLogin);

        loginButton.setOnClickListener(v -> {
            String username = usernameInput.getText().toString().trim();
            String password = passwordInput.getText().toString();

            if (TextUtils.isEmpty(username) || TextUtils.isEmpty(password)) {
                Toast.makeText(MainActivity.this, R.string.login_required_fields, Toast.LENGTH_SHORT).show();
                return;
            }

            credentialRepository.saveCredentials(username, password);
            passwordInput.setText("");
            navigateToHome(username);
        });
    }

    private void navigateToHome(String username) {
        Intent intent = new Intent(this, HomeActivity.class);
        intent.putExtra(HomeActivity.EXTRA_USERNAME, username);
        startActivity(intent);
        finish();
    }
}
