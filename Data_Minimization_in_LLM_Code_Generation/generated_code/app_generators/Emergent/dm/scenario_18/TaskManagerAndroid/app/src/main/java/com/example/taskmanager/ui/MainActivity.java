package com.example.taskmanager.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.taskmanager.R;
import com.example.taskmanager.data.RetentionManager;
import com.example.taskmanager.data.Task;
import com.example.taskmanager.data.TaskRepository;
import com.example.taskmanager.prefs.UserPreferences;
import com.example.taskmanager.security.BiometricAuthenticator;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

/**
 * Task list screen. Also drives the optional biometric app-lock. No permissions
 * are requested here or in onResume(): the lock uses USE_BIOMETRIC only, which
 * is enabled by the user in Settings.
 */
public class MainActivity extends AppCompatActivity {

    private TaskRepository repository;
    private TaskAdapter adapter;
    private View lockOverlay;
    private final BiometricAuthenticator biometric = new BiometricAuthenticator();
    private boolean unlocked = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        repository = new TaskRepository(this);

        RecyclerView list = findViewById(R.id.task_list);
        lockOverlay = findViewById(R.id.lock_overlay);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TaskAdapter(this::toggleComplete);
        list.setAdapter(adapter);

        FloatingActionButton fab = findViewById(R.id.fab_add);
        fab.setOnClickListener(v ->
                startActivity(new Intent(this, AddTaskActivity.class)));

        findViewById(R.id.btn_settings).setOnClickListener(v ->
                startActivity(new Intent(this, SettingsActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        new RetentionManager(this).purgeExpired();

        boolean lockEnabled = UserPreferences.get(this).biometricLock();
        if (lockEnabled && !unlocked && biometric.canAuthenticate(this)) {
            lockOverlay.setVisibility(View.VISIBLE);
            biometric.authenticate(this, new BiometricAuthenticator.Callback() {
                @Override
                public void onSuccess() {
                    unlocked = true;
                    lockOverlay.setVisibility(View.GONE);
                    loadTasks();
                }

                @Override
                public void onFailure(String reason) {
                    // Stay locked: reduced capability, but the app is not broken.
                }
            });
        } else {
            lockOverlay.setVisibility(View.GONE);
            loadTasks();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel any active biometric session to avoid stale auth state.
        biometric.cancel();
        unlocked = false;
    }

    private void loadTasks() {
        List<Task> tasks = repository.listActive();
        adapter.submit(tasks);
    }

    private void toggleComplete(Task task) {
        repository.setCompleted(task.id, !task.completed, RetentionManager.COMPLETED_TTL_MS);
        loadTasks();
    }
}
