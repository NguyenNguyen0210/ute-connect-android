package com.ute.connect.feature.account.auth;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.ute.connect.R;
import com.ute.connect.core.utils.Constants;
import com.ute.connect.core.utils.PasswordStrengthUtils;
import com.ute.connect.databinding.FragmentResetPasswordBinding;
import com.ute.connect.feature.account.viewmodel.AuthViewModel;

/**
 * [TV1] Screen 05 — Đặt lại mật khẩu (Figma 1:67).
 */
public class ResetPasswordFragment extends Fragment {
    private FragmentResetPasswordBinding binding;
    private AuthViewModel viewModel;
    private String argOobCode = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentResetPasswordBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        argOobCode = getArguments() != null ? getArguments().getString(Constants.ARG_OOB_CODE, "") : "";
        if (!argOobCode.isEmpty()) {
            binding.tilOobCode.setVisibility(View.GONE);
        }

        binding.btnBack.setOnClickListener(v -> NavHostFragment.findNavController(this).navigateUp());
        binding.btnResetPassword.setOnClickListener(v -> attemptReset());
        setupPasswordStrengthWatcher();
        observeViewModel();
    }

    private void setupPasswordStrengthWatcher() {
        binding.etNewPassword.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                String password = s != null ? s.toString() : "";
                if (password.isEmpty()) {
                    binding.pbStrength.setProgress(0);
                    binding.tvStrengthLabel.setVisibility(View.GONE);
                    return;
                }
                PasswordStrengthUtils.Strength strength = PasswordStrengthUtils.evaluate(password);
                int color = ContextCompat.getColor(requireContext(), strength.getColorRes());
                int progress = strength == PasswordStrengthUtils.Strength.STRONG ? 100
                        : (strength == PasswordStrengthUtils.Strength.MEDIUM ? 66 : 33);

                binding.pbStrength.setProgress(progress);
                binding.pbStrength.setProgressTintList(ColorStateList.valueOf(color));
                binding.tvStrengthLabel.setText(getString(R.string.tv1_reset_strength_label, strength.getLabel()));
                binding.tvStrengthLabel.setTextColor(color);
                binding.tvStrengthLabel.setVisibility(View.VISIBLE);
            }
        });
    }

    private void attemptReset() {
        binding.tilNewPassword.setError(null);
        binding.tilConfirmPassword.setError(null);
        binding.tvError.setVisibility(View.GONE);
        viewModel.clearError();

        String newPassword = binding.etNewPassword.getText() != null
                ? binding.etNewPassword.getText().toString() : "";
        String confirmPassword = binding.etConfirmPassword.getText() != null
                ? binding.etConfirmPassword.getText().toString() : "";

        String pwErr = AuthValidator.validateLoginPassword(newPassword);
        if (pwErr != null) {
            binding.tilNewPassword.setError(pwErr);
            return;
        }

        String confirmErr = AuthValidator.validateConfirmPassword(newPassword, confirmPassword);
        if (confirmErr != null) {
            binding.tilConfirmPassword.setError(confirmErr);
            return;
        }

        String code = !argOobCode.isEmpty() ? argOobCode
                : (binding.etOobCode.getText() != null ? binding.etOobCode.getText().toString() : "");
        viewModel.confirmPasswordReset(code, newPassword);
    }

    private void observeViewModel() {
        viewModel.getIsLoading().observe(getViewLifecycleOwner(), loading -> {
            boolean isBusy = Boolean.TRUE.equals(loading);
            binding.progressBar.setVisibility(isBusy ? View.VISIBLE : View.GONE);
            binding.btnResetPassword.setEnabled(!isBusy);
            binding.btnResetPassword.setText(isBusy ? "" : getString(R.string.tv1_reset_button));
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), error -> {
            if (error != null && !error.isEmpty()) {
                binding.tvError.setText(error);
                binding.tvError.setVisibility(View.VISIBLE);
            } else {
                binding.tvError.setVisibility(View.GONE);
            }
        });

        viewModel.getPasswordResetDone().observe(getViewLifecycleOwner(), done -> {
            if (Boolean.TRUE.equals(done)) {
                viewModel.consumePasswordResetDone();
                Toast.makeText(requireContext(), R.string.tv1_reset_success, Toast.LENGTH_SHORT).show();
                NavHostFragment.findNavController(this).navigate(R.id.action_reset_to_login);
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
