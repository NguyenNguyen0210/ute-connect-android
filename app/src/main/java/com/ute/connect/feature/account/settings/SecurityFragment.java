package com.ute.connect.feature.account.settings;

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
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.ute.connect.R;
import com.ute.connect.core.firebase.FirebaseService;
import com.ute.connect.core.model.UserSession;
import com.ute.connect.core.session.SessionManager;
import com.ute.connect.core.utils.PasswordStrengthUtils;
import com.ute.connect.databinding.BottomSheetChangePasswordBinding;
import com.ute.connect.databinding.BottomSheetSessionsBinding;
import com.ute.connect.databinding.FragmentSecurityBinding;
import com.ute.connect.feature.account.auth.AuthValidator;
import com.ute.connect.feature.account.viewmodel.ProfileSettingsViewModel;

import java.util.List;

/**
 * [TV1] Screen 19 — Bảo mật tài khoản (Figma 1:578).
 */
public class SecurityFragment extends Fragment {
    private FragmentSecurityBinding binding;
    private ProfileSettingsViewModel viewModel;

    private BottomSheetDialog changePwDialog;
    private BottomSheetChangePasswordBinding changePwBinding;
    private BottomSheetDialog sessionsDialog;
    private BottomSheetSessionsBinding sessionsBinding;
    private SessionAdapter sessionAdapter;
    private boolean pendingCurrentSessionSignOut = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSecurityBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ProfileSettingsViewModel.class);

        binding.tvEmail.setText(SessionManager.getCurrentEmail());
        binding.tvSessionsDesc.setText(getString(R.string.tv1_security_sessions_desc, 1));

        binding.btnBack.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());
        binding.rowChangePassword.setOnClickListener(v -> showChangePasswordSheet());
        binding.rowSessions.setOnClickListener(v -> showSessionsSheet());

        observeViewModel();
        viewModel.loadCurrentUser();
        viewModel.loadSessions();
    }

    private void showChangePasswordSheet() {
        changePwDialog = new BottomSheetDialog(requireContext());
        changePwBinding = BottomSheetChangePasswordBinding.inflate(getLayoutInflater());
        changePwDialog.setContentView(changePwBinding.getRoot());

        changePwBinding.etNewPassword.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                if (changePwBinding == null) {
                    return;
                }
                String pw = s != null ? s.toString() : "";
                if (pw.isEmpty()) {
                    changePwBinding.pbStrength.setProgress(0);
                    changePwBinding.tvStrengthLabel.setVisibility(View.GONE);
                    return;
                }
                PasswordStrengthUtils.Strength strength = PasswordStrengthUtils.evaluate(pw);
                int color = ContextCompat.getColor(requireContext(), strength.getColorRes());
                int progress = strength == PasswordStrengthUtils.Strength.STRONG ? 100
                        : (strength == PasswordStrengthUtils.Strength.MEDIUM ? 66 : 33);
                changePwBinding.pbStrength.setProgress(progress);
                changePwBinding.pbStrength.setProgressTintList(ColorStateList.valueOf(color));
                changePwBinding.tvStrengthLabel.setText(
                        getString(R.string.tv1_reset_strength_label, strength.getLabel()));
                changePwBinding.tvStrengthLabel.setTextColor(color);
                changePwBinding.tvStrengthLabel.setVisibility(View.VISIBLE);
            }
        });

        changePwBinding.btnSubmitChangePw.setOnClickListener(v -> submitPasswordChange());
        changePwDialog.setOnDismissListener(d -> changePwBinding = null);
        changePwDialog.show();
    }

    private void submitPasswordChange() {
        if (changePwBinding == null) {
            return;
        }
        changePwBinding.tilCurrentPassword.setError(null);
        changePwBinding.tilNewPassword.setError(null);
        changePwBinding.tilConfirmPassword.setError(null);
        changePwBinding.tvError.setVisibility(View.GONE);
        viewModel.clearError();

        String currentPw = changePwBinding.etCurrentPassword.getText() != null
                ? changePwBinding.etCurrentPassword.getText().toString() : "";
        String newPw = changePwBinding.etNewPassword.getText() != null
                ? changePwBinding.etNewPassword.getText().toString() : "";
        String confirmPw = changePwBinding.etConfirmPassword.getText() != null
                ? changePwBinding.etConfirmPassword.getText().toString() : "";

        String currentErr = AuthValidator.validateLoginPassword(currentPw);
        if (currentErr != null) {
            changePwBinding.tilCurrentPassword.setError(currentErr);
            return;
        }
        String newErr = AuthValidator.validateLoginPassword(newPw);
        if (newErr != null) {
            changePwBinding.tilNewPassword.setError(newErr);
            return;
        }
        String confirmErr = AuthValidator.validateConfirmPassword(newPw, confirmPw);
        if (confirmErr != null) {
            changePwBinding.tilConfirmPassword.setError(confirmErr);
            return;
        }

        viewModel.changePassword(currentPw, newPw);
    }

    private void showSessionsSheet() {
        sessionsDialog = new BottomSheetDialog(requireContext());
        sessionsBinding = BottomSheetSessionsBinding.inflate(getLayoutInflater());
        sessionsDialog.setContentView(sessionsBinding.getRoot());

        sessionAdapter = new SessionAdapter(this::confirmRevokeSession);
        sessionsBinding.rvSessions.setLayoutManager(new LinearLayoutManager(requireContext()));
        sessionsBinding.rvSessions.setAdapter(sessionAdapter);

        List<UserSession> current = viewModel.getSessions().getValue();
        if (current != null) {
            bindSessionsToSheet(current);
        }

        sessionsDialog.setOnDismissListener(d -> {
            sessionsBinding = null;
            sessionAdapter = null;
        });
        sessionsDialog.show();
        viewModel.loadSessions();
    }

    private void confirmRevokeSession(@NonNull UserSession session) {
        String device = session.getDeviceName() != null && !session.getDeviceName().isEmpty()
                ? session.getDeviceName() : "Thiết bị";
        boolean isCurrent = session.isCurrent();
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(isCurrent
                        ? R.string.tv1_security_session_revoke_title
                        : R.string.tv1_security_session_remove_title)
                .setMessage(getString(isCurrent
                        ? R.string.tv1_security_session_revoke_msg
                        : R.string.tv1_security_session_remove_msg, device))
                .setNegativeButton(R.string.tv1_settings_cancel, null)
                .setPositiveButton(isCurrent
                        ? R.string.tv1_security_session_revoke
                        : R.string.tv1_security_session_remove_record, (d, which) -> {
                    pendingCurrentSessionSignOut = isCurrent;
                    viewModel.revokeSession(session.getSessionId());
                })
                .show();
    }

    private void bindSessionsToSheet(@NonNull List<UserSession> list) {
        if (sessionsBinding == null || sessionAdapter == null) {
            return;
        }
        boolean fromFirestore = Boolean.TRUE.equals(viewModel.getSessionsFromFirestore().getValue());
        sessionsBinding.tvSessionsSource.setText(fromFirestore
                ? R.string.tv1_security_sessions_source_firestore
                : R.string.tv1_security_sessions_source_local);
        sessionAdapter.submitList(list);
        boolean empty = list.isEmpty();
        sessionsBinding.rvSessions.setVisibility(empty ? View.GONE : View.VISIBLE);
        sessionsBinding.tvEmptySessions.setVisibility(empty ? View.VISIBLE : View.GONE);
    }

    private void observeViewModel() {
        viewModel.getUser().observe(getViewLifecycleOwner(), user -> {
            if (user == null) {
                return;
            }
            if (user.getEmail() != null && !user.getEmail().isEmpty()) {
                binding.tvEmail.setText(user.getEmail());
            }
            FirebaseAuth auth = FirebaseService.getInstance().getAuth();
            FirebaseUser fbUser = auth != null ? auth.getCurrentUser() : null;
            if (fbUser != null && !fbUser.isAnonymous()) {
                fbUser.reload().addOnCompleteListener(task -> {
                    if (binding == null || !isAdded()) {
                        return;
                    }
                    FirebaseUser refreshed = auth.getCurrentUser();
                    boolean fbVerified = refreshed != null && refreshed.isEmailVerified();
                    bindEmailVerificationBadge(fbVerified);
                });
            } else {
                bindEmailVerificationBadge(false);
            }
        });

        viewModel.getSessions().observe(getViewLifecycleOwner(), list -> {
            if (list == null) {
                return;
            }
            binding.tvSessionsDesc.setText(
                    getString(R.string.tv1_security_sessions_desc, list.size()));
            bindSessionsToSheet(list);
        });

        viewModel.getIsLoading().observe(getViewLifecycleOwner(), loading -> {
            if (changePwBinding == null) {
                return;
            }
            boolean busy = Boolean.TRUE.equals(loading);
            changePwBinding.progressBar.setVisibility(busy ? View.VISIBLE : View.GONE);
            changePwBinding.btnSubmitChangePw.setEnabled(!busy);
            changePwBinding.btnSubmitChangePw.setText(
                    busy ? "" : getString(R.string.tv1_security_change_pw_button));
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), error -> {
            if (error == null || error.isEmpty()) {
                if (changePwBinding != null) {
                    changePwBinding.tvError.setVisibility(View.GONE);
                }
                return;
            }
            if (changePwBinding != null) {
                changePwBinding.tvError.setText(error);
                changePwBinding.tvError.setVisibility(View.VISIBLE);
            } else {
                Toast.makeText(requireContext(), error, Toast.LENGTH_SHORT).show();
                viewModel.clearError();
            }
        });

        viewModel.getPasswordChanged().observe(getViewLifecycleOwner(), changed -> {
            if (Boolean.TRUE.equals(changed)) {
                viewModel.consumePasswordChanged();
                if (changePwDialog != null && changePwDialog.isShowing()) {
                    changePwDialog.dismiss();
                }
                Toast.makeText(requireContext(),
                        R.string.tv1_security_change_pw_success, Toast.LENGTH_SHORT).show();
            }
        });

        viewModel.getRevokedSessionId().observe(getViewLifecycleOwner(), revokedId -> {
            if (revokedId == null || revokedId.isEmpty()) {
                return;
            }
            viewModel.consumeRevokedSessionId();
            if (pendingCurrentSessionSignOut) {
                Toast.makeText(requireContext(),
                        R.string.tv1_security_session_revoked, Toast.LENGTH_SHORT).show();
                pendingCurrentSessionSignOut = false;
                if (sessionsDialog != null && sessionsDialog.isShowing()) {
                    sessionsDialog.dismiss();
                }
                viewModel.signOut();
                NavOptions navOptions = new NavOptions.Builder()
                        .setPopUpTo(R.id.nav_graph, true)
                        .build();
                NavHostFragment.findNavController(this)
                        .navigate(R.id.loginFragment, null, navOptions);
            } else {
                Toast.makeText(requireContext(),
                        R.string.tv1_security_session_removed, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void bindEmailVerificationBadge(boolean firebaseVerified) {
        if (binding == null) {
            return;
        }
        if (firebaseVerified) {
            binding.tvEmailStatus.setText(R.string.tv1_security_email_verified_firebase);
            binding.tvEmailStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.ute_success));
        } else {
            binding.tvEmailStatus.setText(R.string.tv1_security_email_unverified);
            binding.tvEmailStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.ute_warning));
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (changePwDialog != null && changePwDialog.isShowing()) {
            changePwDialog.dismiss();
        }
        if (sessionsDialog != null && sessionsDialog.isShowing()) {
            sessionsDialog.dismiss();
        }
        binding = null;
    }
}
