package com.ute.connect.feature.account.auth;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.ute.connect.R;
import com.ute.connect.core.session.SessionManager;
import com.ute.connect.core.utils.Constants;
import com.ute.connect.core.utils.ValidationUtils;
import com.ute.connect.databinding.FragmentVerifyEmailBinding;
import com.ute.connect.feature.account.viewmodel.AuthViewModel;

/**
 * [TV1] Screen 03 — Xác minh email qua Firebase Authentication.
 */
public class VerifyEmailFragment extends Fragment {
    public static final String ARG_EMAIL_SENT = "emailSent";
    public static final String ARG_INITIAL_SEND_ERROR = "initialSendError";

    private FragmentVerifyEmailBinding binding;
    private AuthViewModel viewModel;
    private CountDownTimer resendTimer;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentVerifyEmailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        String argEmail = getArguments() != null ? getArguments().getString(Constants.ARG_EMAIL, "") : "";
        String targetEmail = !argEmail.isEmpty() ? argEmail : SessionManager.getCurrentEmail();
        String masked = ValidationUtils.maskEmail(targetEmail);
        binding.tvMaskedEmail.setText(masked.isEmpty() ? targetEmail : masked);

        if (viewModel.consumeInitialVerifyBanner() && getArguments() != null) {
            boolean emailSent = getArguments().getBoolean(ARG_EMAIL_SENT, false);
            String initialError = getArguments().getString(ARG_INITIAL_SEND_ERROR, "");
            if (emailSent) {
                viewModel.startResendCooldownIfNeeded();
                binding.tvStatus.setText(R.string.tv1_verify_email_sent_status);
                binding.tvStatus.setVisibility(View.VISIBLE);
            } else if (initialError != null && !initialError.trim().isEmpty()) {
                binding.tvError.setText(initialError);
                binding.tvError.setVisibility(View.VISIBLE);
            }
        }

        binding.btnBack.setOnClickListener(v -> exitToDestination(R.id.loginFragment));
        binding.tvBackToLogin.setOnClickListener(v -> exitToDestination(R.id.loginFragment));
        binding.tvChangeEmail.setOnClickListener(v -> exitToDestination(R.id.registerFragment));
        binding.btnCheckVerified.setOnClickListener(v -> {
            binding.tvError.setVisibility(View.GONE);
            viewModel.checkEmailVerified(false);
        });
        binding.btnResendEmail.setOnClickListener(v -> {
            binding.tvError.setVisibility(View.GONE);
            binding.tvStatus.setVisibility(View.GONE);
            viewModel.sendVerificationEmail();
        });

        observeViewModel();
        syncResendButtonWithCooldown();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null && SessionManager.isLoggedIn()) {
            viewModel.checkEmailVerified(true);
        }
    }

    private void syncResendButtonWithCooldown() {
        long remainingMs = viewModel.getResendRemainingMs();
        if (remainingMs > 0L) {
            startResendCountdown(remainingMs);
        } else if (binding != null) {
            boolean sending = Boolean.TRUE.equals(viewModel.getIsSendingEmail().getValue());
            binding.btnResendEmail.setEnabled(!sending);
            binding.btnResendEmail.setText(R.string.tv1_verify_resend_button);
        }
    }

    private void startResendCountdown(long durationMs) {
        if (resendTimer != null) {
            resendTimer.cancel();
        }
        if (binding == null) {
            return;
        }
        binding.btnResendEmail.setEnabled(false);
        resendTimer = new CountDownTimer(durationMs, 1_000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                if (binding == null) {
                    return;
                }
                int seconds = (int) Math.ceil(millisUntilFinished / 1_000.0);
                binding.btnResendEmail.setText(getString(R.string.tv1_verify_resend_countdown, seconds));
            }

            @Override
            public void onFinish() {
                if (binding == null) {
                    return;
                }
                boolean sending = Boolean.TRUE.equals(viewModel.getIsSendingEmail().getValue());
                binding.btnResendEmail.setEnabled(!sending);
                binding.btnResendEmail.setText(R.string.tv1_verify_resend_button);
            }
        }.start();
    }

    private void observeViewModel() {
        viewModel.getIsLoading().observe(getViewLifecycleOwner(), loading -> {
            boolean isBusy = Boolean.TRUE.equals(loading);
            binding.progressBar.setVisibility(isBusy ? View.VISIBLE : View.GONE);
            binding.btnCheckVerified.setEnabled(!isBusy);
            binding.btnCheckVerified.setText(isBusy ? "" : getString(R.string.tv1_verify_primary_button));
        });

        viewModel.getIsSendingEmail().observe(getViewLifecycleOwner(), sending -> {
            if (Boolean.TRUE.equals(sending)) {
                binding.btnResendEmail.setEnabled(false);
            } else {
                syncResendButtonWithCooldown();
            }
        });

        viewModel.getVerificationEmailSentEvent().observe(getViewLifecycleOwner(), sent -> {
            if (Boolean.TRUE.equals(sent)) {
                viewModel.consumeVerificationEmailSentEvent();
                binding.tvError.setVisibility(View.GONE);
                binding.tvStatus.setText(R.string.tv1_verify_email_sent_status);
                binding.tvStatus.setVisibility(View.VISIBLE);
                syncResendButtonWithCooldown();
            }
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), error -> {
            if (error != null && !error.isEmpty()) {
                binding.tvStatus.setVisibility(View.GONE);
                binding.tvError.setText(error);
                binding.tvError.setVisibility(View.VISIBLE);
            } else {
                binding.tvError.setVisibility(View.GONE);
            }
        });

        viewModel.getVerifiedNextDestination().observe(getViewLifecycleOwner(), dest -> {
            if (dest == null) {
                return;
            }
            viewModel.consumeVerifiedNextDestination();
            Toast.makeText(requireContext(), R.string.tv1_verify_success_firebase, Toast.LENGTH_SHORT).show();
            if (dest == SessionManager.StartDestination.HOME) {
                NavHostFragment.findNavController(this).navigate(R.id.action_verify_to_home);
            } else {
                NavHostFragment.findNavController(this).navigate(R.id.action_verify_to_onboarding);
            }
        });
    }

    private void exitToDestination(int destinationId) {
        SessionManager.signOut();
        NavOptions navOptions = new NavOptions.Builder()
                .setPopUpTo(R.id.nav_graph, true)
                .build();
        NavHostFragment.findNavController(this).navigate(destinationId, null, navOptions);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (resendTimer != null) {
            resendTimer.cancel();
            resendTimer = null;
        }
        binding = null;
    }
}
