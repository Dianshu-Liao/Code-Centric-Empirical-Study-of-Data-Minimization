package com.syncprofile.app.ui;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.snackbar.Snackbar;
import com.syncprofile.app.R;
import com.syncprofile.app.data.UserProfile;
import com.syncprofile.app.databinding.FragmentProfileBinding;

public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    private ProfileViewModel viewModel;

    public static ProfileFragment newInstance() {
        return new ProfileFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(ProfileViewModel.class);

        setupObservers();
        setupListeners();
        loadProfile();
    }

    private void setupObservers() {
        viewModel.getProfile().observe(getViewLifecycleOwner(), profile -> {
            if (profile != null) {
                populateForm(profile);
            }
        });

        viewModel.getSaveSuccess().observe(getViewLifecycleOwner(), success -> {
            if (success != null && success) {
                Snackbar.make(binding.getRoot(), "Profile saved", Snackbar.LENGTH_SHORT).show();
            }
        });

        viewModel.getSyncStatus().observe(getViewLifecycleOwner(), status -> {
            if (status != null) {
                binding.tvSyncStatus.setText(status);
            }
        });

        viewModel.getIsLoading().observe(getViewLifecycleOwner(), loading -> {
            if (loading != null) {
                binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
            }
        });
    }

    private void setupListeners() {
        binding.btnSave.setOnClickListener(v -> saveProfile());

        binding.btnSyncNow.setOnClickListener(v -> viewModel.syncNow());

        binding.btnPullFromServer.setOnClickListener(v -> viewModel.pullFromServer());
    }

    private void loadProfile() {
        viewModel.pullFromServer();
    }

    private void populateForm(UserProfile profile) {
        binding.etFullName.setText(profile.getFullName());
        binding.etEmail.setText(profile.getEmail());
        binding.etPhone.setText(profile.getPhone());
        binding.etAddress.setText(profile.getAddress());
        binding.etBio.setText(profile.getBio());
    }

    private void saveProfile() {
        String fullName = binding.etFullName.getText().toString().trim();
        String email = binding.etEmail.getText().toString().trim();

        if (TextUtils.isEmpty(fullName)) {
            binding.tilFullName.setError("Full name is required");
            return;
        }
        binding.tilFullName.setError(null);

        if (TextUtils.isEmpty(email)) {
            binding.tilEmail.setError("Email is required");
            return;
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.setError("Invalid email address");
            return;
        }
        binding.tilEmail.setError(null);

        UserProfile profile = new UserProfile();
        profile.setId("default");
        profile.setFullName(fullName);
        profile.setEmail(email);
        profile.setPhone(binding.etPhone.getText().toString().trim());
        profile.setAddress(binding.etAddress.getText().toString().trim());
        profile.setBio(binding.etBio.getText().toString().trim());
        profile.setUpdatedAt(System.currentTimeMillis());

        viewModel.saveProfile(profile);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
