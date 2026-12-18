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

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.ute.connect.R;
import com.ute.connect.core.firebase.FirebaseService;
import com.ute.connect.core.session.SessionManager;
import com.ute.connect.core.utils.Constants;
import com.ute.connect.databinding.FragmentLoginBinding;
import com.ute.connect.feature.account.viewmodel.AuthViewModel;

/**
 * [TV1] Screen 01 — Đăng nhập (Figma 1:2).
 */
public class LoginFragment extends Fragment {
    private FragmentLoginBinding binding;
    private AuthViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentLoginBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        binding.btnLogin.setOnClickListener(v -> attemptLogin());
        binding.tvRegisterLink.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_login_to_register));
        binding.tvForgotPassword.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_login_to_forgot));

        observeViewModel();
    }

    private void attemptLogin() {
        binding.tilEmail.setError(null);
        binding.tilPassword.setError(null);
        binding.tvError.setVisibility(View.GONE);
        viewModel.clearError();

        String email = binding.etEmail.getText() != null
                ? binding.etEmail.getText().toString() : "";
        String password = binding.etPassword.getText() != null
                ? binding.etPassword.getText().toString() : "";

        String emailErr = AuthValidator.validateLoginEmail(email);
        if (emailErr != null) {
            binding.tilEmail.setError(emailErr);
            return;
        }

        String passwordErr = AuthValidator.validateLoginPassword(password);
        if (passwordErr != null) {
            binding.tilPassword.setError(passwordErr);
            return;
        }

        viewModel.login(email, password);
    }

    private void observeViewModel() {
        viewModel.getIsLoading().observe(getViewLifecycleOwner(), loading -> {
            boolean isBusy = Boolean.TRUE.equals(loading);
            binding.progressBar.setVisibility(isBusy ? View.VISIBLE : View.GONE);
            binding.btnLogin.setEnabled(!isBusy);
            binding.btnLogin.setText(isBusy ? "" : getString(R.string.tv1_login_button));
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), error -> {
            if (error != null && !error.isEmpty()) {
                binding.tvError.setText(error);
                binding.tvError.setVisibility(View.VISIBLE);
            } else {
                binding.tvError.setVisibility(View.GONE);
            }
        });

        viewModel.getLoggedInUser().observe(getViewLifecycleOwner(), user -> {
            if (user == null) {
                return;
            }
            viewModel.consumeLoggedInUser();
            FirebaseAuth auth = FirebaseService.getInstance().getAuth();
            FirebaseUser fbUser = auth != null ? auth.getCurrentUser() : null;
            boolean firebaseVerified = fbUser != null && fbUser.isEmailVerified();
            boolean verificationCompleted = user.hasCompletedVerification(firebaseVerified);
            SessionManager.StartDestination dest = SessionManager.resolveStartDestination(
                    true, verificationCompleted, user.isOnboardingCompleted());
            if (dest == SessionManager.StartDestination.VERIFY_EMAIL) {
                Bundle args = new Bundle();
                String mail = user.getEmail() != null && !user.getEmail().isEmpty()
                        ? user.getEmail() : SessionManager.getCurrentEmail();
                args.putString(Constants.ARG_EMAIL, mail);
                NavHostFragment.findNavController(this).navigate(R.id.action_login_to_verify, args);
            } else if (dest == SessionManager.StartDestination.ONBOARDING) {
                NavHostFragment.findNavController(this).navigate(R.id.action_login_to_onboarding);
            } else {
                NavHostFragment.findNavController(this).navigate(R.id.action_login_to_home);
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
