package com.example.draftsapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Entry-point activity.
 *
 * No permissions are requested here or anywhere else — the app
 * only stores data locally and does not access the network, camera,
 * contacts, or any other sensitive resource on its own.
 */
public final class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Button composeBtn  = findViewById(R.id.btn_compose);
        Button draftsBtn   = findViewById(R.id.btn_view_drafts);

        composeBtn.setOnClickListener(v -> {
            startActivity(new Intent(this, ComposeActivity.class));
        });

        draftsBtn.setOnClickListener(v -> {
            startActivity(new Intent(this, DraftsListActivity.class));
        });
    }
}
