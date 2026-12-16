package com.ute.connect.feature.account.settings;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.ute.connect.R;
import com.ute.connect.databinding.BottomSheetNotificationPrefsBinding;
import com.ute.connect.databinding.FragmentSettingsBinding;
import com.ute.connect.feature.account.data.ProfileSettingsRepository.NotificationPrefs;
import com.ute.connect.feature.account.viewmodel.ProfileSettingsViewModel;

/**
 * [TV1] Screen 18 — Cài đặt (Figma 1:541).
 */
public class SettingsFragment extends Fragment {
    private FragmentSettingsBinding binding;
    private ProfileSettingsViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ProfileSettingsViewModel.class);

        binding.btnBack.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());
        binding.rowSecurity.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_settings_to_security));
        binding.rowSavedPosts.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_settings_to_saved));
        binding.rowLegal.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_settings_to_legal));
        binding.rowNotifications.setOnClickListener(v -> showNotificationPrefsSheet());
        binding.btnLogout.setOnClickListener(v -> showLogoutConfirmDialog());

        observeViewModel();
        viewModel.loadNotificationPrefs(requireContext());
    }

    private void showNotificationPrefsSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        BottomSheetNotificationPrefsBinding sheetBinding =
                BottomSheetNotificationPrefsBinding.inflate(getLayoutInflater());
        dialog.setContentView(sheetBinding.getRoot());

        NotificationPrefs current = viewModel.getNotificationPrefs().getValue();
        sheetBinding.swComments.setChecked(current == null || current.notifyComments);
        sheetBinding.swUpvotes.setChecked(current == null || current.notifyUpvotes);
        sheetBinding.swCommunities.setChecked(current == null || current.notifyCommunities);

        sheetBinding.btnSavePrefs.setOnClickListener(v -> {
            viewModel.saveNotificationPrefs(
                    requireContext(),
                    sheetBinding.swComments.isChecked(),
                    sheetBinding.swUpvotes.isChecked(),
                    sheetBinding.swCommunities.isChecked()
            );
            dialog.dismiss();
        });

        dialog.show();
    }

    private void showLogoutConfirmDialog() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.tv1_settings_logout_confirm_title)
                .setMessage(R.string.tv1_settings_logout_confirm_msg)
                .setNegativeButton(R.string.tv1_settings_cancel, null)
                .setPositiveButton(R.string.tv1_settings_logout_confirm_action, (d, which) -> {
                    viewModel.signOut();
                    NavHostFragment.findNavController(this)
                            .navigate(R.id.action_settings_to_login);
                })
                .show();
    }

    private void observeViewModel() {
        viewModel.getPrefsSaved().observe(getViewLifecycleOwner(), saved -> {
            if (Boolean.TRUE.equals(saved)) {
                viewModel.consumePrefsSaved();
                Toast.makeText(requireContext(),
                        R.string.tv1_notif_prefs_saved, Toast.LENGTH_SHORT).show();
            }
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), error -> {
            if (error != null && !error.isEmpty()) {
                Toast.makeText(requireContext(), error, Toast.LENGTH_SHORT).show();
                viewModel.clearError();
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
