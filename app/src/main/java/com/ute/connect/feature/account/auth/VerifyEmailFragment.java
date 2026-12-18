package com.ute.connect.feature.account.auth;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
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
 * [TV1] Screen 03 — Xác minh email (Figma 1:37).
 * Supports hybrid verification: 6-digit Firestore OTP or Firebase email verification link.
 */
public class VerifyEmailFragment extends Fragment {
    private static final long RESEND_DURATION_MS = 60_000L;

    private FragmentVerifyEmailBinding binding;
    private AuthViewModel viewModel;
    private EditText[] otpBoxes;
    private CountDownTimer resendTimer;
    private boolean canResend = false;
    private boolean initialOtpSent = false;
    private String targetEmail = "";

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
        targetEmail = !argEmail.isEmpty() ? argEmail : SessionManager.getCurrentEmail();

        String masked = ValidationUtils.maskEmail(targetEmail);
        binding.tvSubtitle.setText(getString(R.string.tv1_verify_subtitle,
                masked.isEmpty() ? targetEmail : masked));

        otpBoxes = new EditText[] {
                binding.etOtp1, binding.etOtp2, binding.etOtp3,
                binding.etOtp4, binding.etOtp5, binding.etOtp6
        };
        setupOtpInputs();

        binding.btnBack.setOnClickListener(v -> handleExitToAuthStart());
        binding.tvChangeEmail.setOnClickListener(v -> handleExitToAuthStart());
        binding.btnVerify.setOnClickListener(v -> submitOtp());
        binding.btnCheckEmailLink.setOnClickListener(v -> {
            binding.tvError.setVisibility(View.GONE);
            viewModel.checkEmailLinkVerified();
        });
        binding.tvResend.setOnClickListener(v -> {
            if (canResend) {
                viewModel.sendVerificationHybrid(targetEmail);
                startResendCountdown();
            }
        });

        observeViewModel();

        if (!initialOtpSent) {
            initialOtpSent = true;
            viewModel.sendVerificationHybrid(targetEmail);
            startResendCountdown();
        }
    }

    private void setupOtpInputs() {
        for (int i = 0; i < otpBoxes.length; i++) {
            final int index = i;
            otpBoxes[i].addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {}

                @Override
                public void afterTextChanged(Editable s) {
                    if (s == null) {
                        return;
                    }
                    String text = s.toString();
                    if (index == 0 && text.length() > 1) {
                        fillPastedOtp(text);
                        return;
                    }
                    if (text.length() == 1 && index < otpBoxes.length - 1) {
                        otpBoxes[index + 1].requestFocus();
                    }
                }
            });

            otpBoxes[i].setOnKeyListener((v, keyCode, event) -> {
                if (keyCode == KeyEvent.KEYCODE_DEL
                        && event.getAction() == KeyEvent.ACTION_DOWN
                        && otpBoxes[index].getText().length() == 0
                        && index > 0) {
                    otpBoxes[index - 1].requestFocus();
                    otpBoxes[index - 1].setText("");
                    return true;
                }
                return false;
            });
        }
    }

    private void fillPastedOtp(@NonNull String raw) {
        String digits = raw.replaceAll("[^0-9]", "");
        for (int i = 0; i < otpBoxes.length; i++) {
            if (i < digits.length()) {
                otpBoxes[i].setText(String.valueOf(digits.charAt(i)));
            } else {
                otpBoxes[i].setText("");
            }
        }
        int focusIdx = Math.min(digits.length(), otpBoxes.length - 1);
        otpBoxes[focusIdx].requestFocus();
        otpBoxes[focusIdx].setSelection(otpBoxes[focusIdx].getText().length());
    }

    private void startResendCountdown() {
        if (resendTimer != null) {
            resendTimer.cancel();
        }
        canResend = false;
        binding.tvResend.setTextColor(ContextCompat.getColor(requireContext(), R.color.ute_text_secondary));
        resendTimer = new CountDownTimer(RESEND_DURATION_MS, 1_000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                if (binding == null) {
                    return;
                }
                long seconds = millisUntilFinished / 1_000L;
                binding.tvResend.setText(getString(R.string.tv1_verify_resend_countdown, (int) seconds));
            }

            @Override
            public void onFinish() {
                if (binding == null) {
                    return;
                }
                canResend = true;
                binding.tvResend.setText(R.string.tv1_verify_resend_now);
                binding.tvResend.setTextColor(ContextCompat.getColor(requireContext(), R.color.ute_primary));
            }
        }.start();
    }

    private void submitOtp() {
        binding.tvError.setVisibility(View.GONE);
        viewModel.clearError();

        StringBuilder code = new StringBuilder();
        for (EditText box : otpBoxes) {
            code.append(box.getText() != null ? box.getText().toString().trim() : "");
        }
        if (code.length() != 6) {
            binding.tvError.setText(R.string.tv1_verify_error_incomplete_otp);
            binding.tvError.setVisibility(View.VISIBLE);
            return;
        }
        viewModel.verifyOtpCode(code.toString());
    }

    private void observeViewModel() {
        viewModel.getIsLoading().observe(getViewLifecycleOwner(), loading -> {
            boolean isBusy = Boolean.TRUE.equals(loading);
            binding.progressBar.setVisibility(isBusy ? View.VISIBLE : View.GONE);
            binding.btnVerify.setEnabled(!isBusy);
            binding.btnCheckEmailLink.setEnabled(!isBusy);
            binding.btnVerify.setText(isBusy ? "" : getString(R.string.tv1_verify_button));
        });

        viewModel.getOtpSentCode().observe(getViewLifecycleOwner(), otp -> {
            if (otp != null && !otp.isEmpty()) {
                binding.tvDemoOtpHint.setText(getString(R.string.tv1_verify_demo_otp_hint, otp));
                binding.tvDemoOtpHint.setVisibility(View.VISIBLE);
            }
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), error -> {
            if (error != null && !error.isEmpty()) {
                binding.tvError.setText(error);
                binding.tvError.setVisibility(View.VISIBLE);
            } else {
                binding.tvError.setVisibility(View.GONE);
            }
        });

        viewModel.getEmailVerified().observe(getViewLifecycleOwner(), verified -> {
            if (Boolean.TRUE.equals(verified)) {
                AuthViewModel.VerificationMethod method = viewModel.getVerifiedMethod().getValue();
                int msgRes = method == AuthViewModel.VerificationMethod.DEMO_OTP
                        ? R.string.tv1_verify_success_demo_otp
                        : R.string.tv1_verify_success_firebase;
                viewModel.consumeEmailVerified();
                Toast.makeText(requireContext(), msgRes, Toast.LENGTH_SHORT).show();
                NavHostFragment.findNavController(this).navigate(R.id.action_verify_to_onboarding);
            }
        });
    }

    private void handleExitToAuthStart() {
        if (!NavHostFragment.findNavController(this).navigateUp()) {
            SessionManager.signOut();
            NavOptions navOptions = new NavOptions.Builder()
                    .setPopUpTo(R.id.nav_graph, true)
                    .build();
            NavHostFragment.findNavController(this).navigate(R.id.loginFragment, null, navOptions);
        }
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
