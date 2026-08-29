package com.example.autologin;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            SharedPrefManager prefManager = SharedPrefManager.getInstance(MainActivity.this);

            if (prefManager.isLoggedIn() && prefManager.hasSavedCredentials()) {
                startActivity(new Intent(MainActivity.this, HomeActivity.class));
            } else if (prefManager.hasSavedCredentials()) {
                startActivity(new Intent(MainActivity.this, LoginActivity.class));
            } else {
                startActivity(new Intent(MainActivity.this, LoginActivity.class));
            }
            finish();
        }, 800);
    }
}
