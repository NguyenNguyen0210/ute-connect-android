package com.ute.connect.feature.account.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.ute.connect.R;
import com.ute.connect.core.utils.Constants;
import com.ute.connect.databinding.FragmentOnboardingBinding;
import com.ute.connect.feature.account.viewmodel.AuthViewModel;

/**
 * [TV1] Screen 06 — Khởi tạo hồ sơ / Onboarding (Figma 1:81).
 */
public class OnboardingFragment extends Fragment {
    private FragmentOnboardingBinding binding;
    private AuthViewModel viewModel;
    private OnboardingCommunityAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentOnboardingBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        setupFacultyDropdown();
        setupCommunitiesList();
        updateSelectedCounter(0);

        binding.btnFinish.setOnClickListener(v -> submitOnboarding());
        binding.tvSkip.setOnClickListener(v -> viewModel.skipOnboarding());

        observeViewModel();
        viewModel.loadSuggestedCommunities();
    }

    private void setupFacultyDropdown() {
        ArrayAdapter<String> facultyAdapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_dropdown_item_1line,
                Constants.FACULTIES
        );
        binding.actvFaculty.setAdapter(facultyAdapter);
    }

    private void setupCommunitiesList() {
        adapter = new OnboardingCommunityAdapter();
        adapter.setOnSelectionChangedListener(this::updateSelectedCounter);
        adapter.setOnLimitReachedListener(() ->
                Toast.makeText(requireContext(), R.string.tv1_onboarding_max_communities, Toast.LENGTH_SHORT).show());
        binding.rvCommunities.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvCommunities.setAdapter(adapter);
    }

    private void updateSelectedCounter(int count) {
        binding.tvSelectedCount.setText(getString(R.string.tv1_onboarding_selected_count, count));
    }

    private void submitOnboarding() {
        binding.tilFaculty.setError(null);
        binding.tvError.setVisibility(View.GONE);
        viewModel.clearError();

        String faculty = binding.actvFaculty.getText() != null
                ? binding.actvFaculty.getText().toString().trim() : "";
        if (faculty.isEmpty()) {
            binding.tilFaculty.setError(getString(R.string.tv1_error_select_faculty));
            return;
        }

        viewModel.completeOnboarding(faculty, adapter.getSelectedSlugs());
    }

    private void observeViewModel() {
        viewModel.getSuggestedCommunities().observe(getViewLifecycleOwner(), communities -> {
            if (communities != null) {
                adapter.submitList(communities);
            }
        });

        viewModel.getIsLoading().observe(getViewLifecycleOwner(), loading -> {
            boolean isBusy = Boolean.TRUE.equals(loading);
            binding.progressBar.setVisibility(isBusy ? View.VISIBLE : View.GONE);
            binding.btnFinish.setEnabled(!isBusy);
            binding.tvSkip.setEnabled(!isBusy);
            binding.btnFinish.setText(isBusy ? "" : getString(R.string.tv1_onboarding_finish));
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), error -> {
            if (error != null && !error.isEmpty()) {
                binding.tvError.setText(error);
                binding.tvError.setVisibility(View.VISIBLE);
            } else {
                binding.tvError.setVisibility(View.GONE);
            }
        });

        viewModel.getOnboardingCompleted().observe(getViewLifecycleOwner(), completed -> {
            if (Boolean.TRUE.equals(completed)) {
                viewModel.consumeOnboardingCompleted();
                NavHostFragment.findNavController(this).navigate(R.id.action_onboarding_to_home);
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
