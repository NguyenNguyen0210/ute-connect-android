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
import com.ute.connect.databinding.FragmentForgotPasswordBinding;
import com.ute.connect.feature.account.viewmodel.AuthViewModel;

/**
 * [TV1] Screen 04 — Quên mật khẩu (Figma 1:54).
 */
public class ForgotPasswordFragment extends Fragment {
    private FragmentForgotPasswordBinding binding;
    private AuthViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentForgotPasswordBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        binding.btnBack.setOnClickListener(v -> NavHostFragment.findNavController(this).navigateUp());
        binding.btnSendReset.setOnClickListener(v -> attemptSendReset());
        binding.btnGoToReset.setOnClickListener(v -> {
            viewModel.consumeResetEmailSent();
            NavHostFragment.findNavController(this).navigate(R.id.action_forgot_to_reset);
        });

        observeViewModel();
    }

    private void attemptSendReset() {
        binding.tilEmail.setError(null);
        binding.tvError.setVisibility(View.GONE);
        viewModel.clearError();

        String email = binding.etEmail.getText() != null
                ? binding.etEmail.getText().toString() : "";
        String emailErr = AuthValidator.validateLoginEmail(email);
        if (emailErr != null) {
            binding.tilEmail.setError(emailErr);
            return;
        }
        viewModel.sendPasswordResetEmail(email);
    }

    private void observeViewModel() {
        viewModel.getIsLoading().observe(getViewLifecycleOwner(), loading -> {
            boolean isBusy = Boolean.TRUE.equals(loading);
            binding.progressBar.setVisibility(isBusy ? View.VISIBLE : View.GONE);
            binding.btnSendReset.setEnabled(!isBusy);
            binding.btnSendReset.setText(isBusy ? "" : getString(R.string.tv1_forgot_button));
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), error -> {
            if (error != null && !error.isEmpty()) {
                binding.tvError.setText(error);
                binding.tvError.setVisibility(View.VISIBLE);
            } else {
                binding.tvError.setVisibility(View.GONE);
            }
        });

        viewModel.getResetEmailSent().observe(getViewLifecycleOwner(), sent -> {
            if (Boolean.TRUE.equals(sent)) {
                binding.layoutSentSuccess.setVisibility(View.VISIBLE);
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
