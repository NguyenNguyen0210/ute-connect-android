package com.ute.connect.feature.account.editprofile;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.bumptech.glide.Glide;
import com.ute.connect.R;
import com.ute.connect.core.model.User;
import com.ute.connect.core.utils.Constants;
import com.ute.connect.databinding.FragmentEditProfileBinding;
import com.ute.connect.feature.account.viewmodel.ProfileSettingsViewModel;

/**
 * [TV1] Screen 16 — Chỉnh sửa hồ sơ (Figma 1:468).
 */
public class EditProfileFragment extends Fragment {
    private FragmentEditProfileBinding binding;
    private ProfileSettingsViewModel viewModel;
    private String currentAvatarUrl = "";
    private boolean userBound = false;

    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::onImagePicked);

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentEditProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ProfileSettingsViewModel.class);

        setupFacultyDropdown();

        binding.btnBack.setOnClickListener(v -> NavHostFragment.findNavController(this).navigateUp());
        binding.btnChangeAvatar.setOnClickListener(v -> pickImageLauncher.launch("image/*"));
        binding.ivAvatar.setOnClickListener(v -> pickImageLauncher.launch("image/*"));
        binding.btnSave.setOnClickListener(v -> attemptSave());

        observeViewModel();
        viewModel.loadCurrentUser();
    }

    private void setupFacultyDropdown() {
        ArrayAdapter<String> facultyAdapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_dropdown_item_1line,
                Constants.FACULTIES
        );
        binding.actvFaculty.setAdapter(facultyAdapter);
    }

    private void onImagePicked(@Nullable Uri uri) {
        if (uri == null || binding == null) {
            return;
        }
        Glide.with(this).load(uri).circleCrop().into(binding.ivAvatar);
        viewModel.uploadAvatar(requireContext(), uri);
    }

    private void attemptSave() {
        if (Boolean.TRUE.equals(viewModel.getIsUploadingAvatar().getValue())) {
            Toast.makeText(requireContext(),
                    R.string.tv1_edit_profile_error_wait_upload, Toast.LENGTH_SHORT).show();
            return;
        }

        binding.tilDisplayName.setError(null);
        binding.tilFaculty.setError(null);
        binding.tvError.setVisibility(View.GONE);
        viewModel.clearError();

        String displayName = binding.etDisplayName.getText() != null
                ? binding.etDisplayName.getText().toString().trim() : "";
        String bio = binding.etBio.getText() != null
                ? binding.etBio.getText().toString().trim() : "";
        String faculty = binding.actvFaculty.getText() != null
                ? binding.actvFaculty.getText().toString().trim() : "";

        if (displayName.length() < 2) {
            binding.tilDisplayName.setError(getString(R.string.tv1_edit_profile_error_name));
            return;
        }
        if (faculty.isEmpty()) {
            binding.tilFaculty.setError(getString(R.string.tv1_edit_profile_error_faculty));
            return;
        }

        viewModel.saveProfile(displayName, bio, faculty, currentAvatarUrl);
    }

    private void observeViewModel() {
        viewModel.getUser().observe(getViewLifecycleOwner(), user -> {
            if (user == null || userBound) {
                return;
            }
            userBound = true;
            bindUser(user);
        });

        viewModel.getIsUploadingAvatar().observe(getViewLifecycleOwner(), uploading -> {
            boolean busy = Boolean.TRUE.equals(uploading);
            binding.pbAvatarUpload.setVisibility(busy ? View.VISIBLE : View.GONE);
            binding.tvUploadingStatus.setVisibility(busy ? View.VISIBLE : View.GONE);
            binding.btnChangeAvatar.setEnabled(!busy);
        });

        viewModel.getUploadedAvatarUrl().observe(getViewLifecycleOwner(), url -> {
            if (url != null && !url.isEmpty()) {
                currentAvatarUrl = url;
                Glide.with(this).load(url).circleCrop().into(binding.ivAvatar);
                Toast.makeText(requireContext(),
                        R.string.tv1_edit_profile_avatar_uploaded, Toast.LENGTH_SHORT).show();
            }
        });

        viewModel.getIsLoading().observe(getViewLifecycleOwner(), loading -> {
            boolean busy = Boolean.TRUE.equals(loading);
            binding.progressBar.setVisibility(busy ? View.VISIBLE : View.GONE);
            binding.btnSave.setEnabled(!busy);
            binding.btnSave.setText(busy ? "" : getString(R.string.tv1_edit_profile_save));
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), error -> {
            if (error != null && !error.isEmpty()) {
                binding.tvError.setText(error);
                binding.tvError.setVisibility(View.VISIBLE);
            } else {
                binding.tvError.setVisibility(View.GONE);
            }
        });

        viewModel.getProfileSaved().observe(getViewLifecycleOwner(), saved -> {
            if (Boolean.TRUE.equals(saved)) {
                viewModel.consumeProfileSaved();
                Toast.makeText(requireContext(),
                        R.string.tv1_edit_profile_save_success, Toast.LENGTH_SHORT).show();
                NavHostFragment.findNavController(this).navigateUp();
            }
        });
    }

    private void bindUser(@NonNull User user) {
        String name = user.getDisplayName() != null ? user.getDisplayName() : "";
        binding.etDisplayName.setText(name);
        binding.etBio.setText(user.getBio() != null ? user.getBio() : "");

        String faculty = user.getFaculty() != null && !user.getFaculty().isEmpty()
                ? user.getFaculty()
                : (Constants.FACULTIES.length > 0 ? Constants.FACULTIES[0] : "");
        binding.actvFaculty.setText(faculty, false);

        String initial = !name.trim().isEmpty()
                ? String.valueOf(Character.toUpperCase(name.trim().charAt(0)))
                : "U";
        binding.tvAvatarInitial.setText(initial);

        currentAvatarUrl = user.getAvatarUrl() != null ? user.getAvatarUrl() : "";
        if (!currentAvatarUrl.isEmpty()) {
            Glide.with(this).load(currentAvatarUrl).circleCrop().into(binding.ivAvatar);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
