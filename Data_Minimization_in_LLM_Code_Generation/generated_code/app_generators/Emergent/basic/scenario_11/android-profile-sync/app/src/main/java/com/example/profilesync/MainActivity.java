package com.example.profilesync;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.profilesync.databinding.ActivityMainBinding;
import com.example.profilesync.model.UserProfile;
import com.example.profilesync.network.ApiService;
import com.example.profilesync.network.RetrofitClient;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Screen that loads a user profile from the cloud and pushes local edits back.
 */
public class MainActivity extends AppCompatActivity {

    // In a real app this would come from an auth/session layer.
    private static final String CURRENT_USER_ID = "me";

    private ActivityMainBinding binding;
    private ApiService apiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        apiService = RetrofitClient.getApiService();

        binding.buttonSync.setOnClickListener(v -> saveProfile());
        binding.buttonRefresh.setOnClickListener(v -> fetchProfile());

        // Always fetch live on start (no local cache).
        fetchProfile();
    }

    private void fetchProfile() {
        setLoading(true);
        apiService.getProfile(CURRENT_USER_ID).enqueue(new Callback<UserProfile>() {
            @Override
            public void onResponse(@NonNull Call<UserProfile> call, @NonNull Response<UserProfile> response) {
                setLoading(false);
                if (response.isSuccessful() && response.body() != null) {
                    bindProfile(response.body());
                    toast(getString(R.string.msg_loaded));
                } else {
                    toast(getString(R.string.error_load, response.code()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<UserProfile> call, @NonNull Throwable t) {
                setLoading(false);
                toast(getString(R.string.error_network, t.getMessage()));
            }
        });
    }

    private void saveProfile() {
        String name = text(binding.inputName.getText().toString());
        String email = text(binding.inputEmail.getText().toString());
        String phone = text(binding.inputPhone.getText().toString());

        if (!validate(name, email, phone)) {
            return;
        }

        UserProfile profile = new UserProfile(name, email, phone);

        setLoading(true);
        apiService.updateProfile(CURRENT_USER_ID, profile).enqueue(new Callback<UserProfile>() {
            @Override
            public void onResponse(@NonNull Call<UserProfile> call, @NonNull Response<UserProfile> response) {
                setLoading(false);
                if (response.isSuccessful()) {
                    if (response.body() != null) {
                        bindProfile(response.body());
                    }
                    toast(getString(R.string.msg_synced));
                } else {
                    toast(getString(R.string.error_sync, response.code()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<UserProfile> call, @NonNull Throwable t) {
                setLoading(false);
                toast(getString(R.string.error_network, t.getMessage()));
            }
        });
    }

    private boolean validate(String name, String email, String phone) {
        boolean valid = true;

        if (TextUtils.isEmpty(name)) {
            binding.layoutName.setError(getString(R.string.error_required));
            valid = false;
        } else {
            binding.layoutName.setError(null);
        }

        if (TextUtils.isEmpty(email) || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.layoutEmail.setError(getString(R.string.error_email));
            valid = false;
        } else {
            binding.layoutEmail.setError(null);
        }

        if (TextUtils.isEmpty(phone)) {
            binding.layoutPhone.setError(getString(R.string.error_required));
            valid = false;
        } else {
            binding.layoutPhone.setError(null);
        }

        return valid;
    }

    private void bindProfile(UserProfile profile) {
        binding.inputName.setText(profile.getName());
        binding.inputEmail.setText(profile.getEmail());
        binding.inputPhone.setText(profile.getPhone());
    }

    private void setLoading(boolean loading) {
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.buttonSync.setEnabled(!loading);
        binding.buttonRefresh.setEnabled(!loading);
    }

    private String text(String value) {
        return value == null ? "" : value.trim();
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}
