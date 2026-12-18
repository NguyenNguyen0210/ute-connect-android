package com.ute.connect.feature.account.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.ute.connect.R;
import com.ute.connect.core.utils.Constants;
import com.ute.connect.databinding.FragmentRegisterBinding;
import com.ute.connect.feature.account.viewmodel.AuthViewModel;

/**
 * [TV1] Screen 02 — Đăng ký (Figma 1:18).
 */
public class RegisterFragment extends Fragment {
    private FragmentRegisterBinding binding;
    private AuthViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentRegisterBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        binding.btnBack.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());
        binding.tvLoginLink.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_register_to_login));
        binding.btnRegister.setOnClickListener(v -> attemptRegister());

        observeViewModel();
    }

    private void attemptRegister() {
        binding.tilDisplayName.setError(null);
        binding.tilEmail.setError(null);
        binding.tilPassword.setError(null);
        binding.tilConfirmPassword.setError(null);
        binding.tvError.setVisibility(View.GONE);
        viewModel.clearError();

        String displayName = binding.etDisplayName.getText() != null
                ? binding.etDisplayName.getText().toString() : "";
        String email = binding.etEmail.getText() != null
                ? binding.etEmail.getText().toString() : "";
        String password = binding.etPassword.getText() != null
                ? binding.etPassword.getText().toString() : "";
        String confirmPassword = binding.etConfirmPassword.getText() != null
                ? binding.etConfirmPassword.getText().toString() : "";

        String nameErr = AuthValidator.validateDisplayName(displayName);
        if (nameErr != null) {
            binding.tilDisplayName.setError(nameErr);
            return;
        }

        String emailErr = AuthValidator.validateRegisterEmail(email);
        if (emailErr != null) {
            binding.tilEmail.setError(emailErr);
            return;
        }

        String passwordErr = AuthValidator.validateLoginPassword(password);
        if (passwordErr != null) {
            binding.tilPassword.setError(passwordErr);
            return;
        }

        String confirmErr = AuthValidator.validateConfirmPassword(password, confirmPassword);
        if (confirmErr != null) {
            binding.tilConfirmPassword.setError(confirmErr);
            return;
        }

        viewModel.register(displayName, email, password);
    }

    private void observeViewModel() {
        viewModel.getIsLoading().observe(getViewLifecycleOwner(), loading -> {
            boolean isBusy = Boolean.TRUE.equals(loading);
            binding.progressBar.setVisibility(isBusy ? View.VISIBLE : View.GONE);
            binding.btnRegister.setEnabled(!isBusy);
            binding.btnRegister.setText(isBusy ? "" : getString(R.string.tv1_register_button));
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), error -> {
            if (error != null && !error.isEmpty()) {
                binding.tvError.setText(error);
                binding.tvError.setVisibility(View.VISIBLE);
            } else {
                binding.tvError.setVisibility(View.GONE);
            }
        });

        viewModel.getRegisterResult().observe(getViewLifecycleOwner(), result -> {
            if (result == null) {
                return;
            }
            viewModel.consumeRegisterResult();
            Bundle args = new Bundle();
            args.putString(Constants.ARG_EMAIL, result.user.getEmail());
            args.putBoolean(VerifyEmailFragment.ARG_EMAIL_SENT, result.verificationEmailSent);
            if (result.verificationEmailError != null) {
                args.putString(VerifyEmailFragment.ARG_INITIAL_SEND_ERROR, result.verificationEmailError);
            }
            NavHostFragment.findNavController(this).navigate(R.id.action_register_to_verify, args);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
