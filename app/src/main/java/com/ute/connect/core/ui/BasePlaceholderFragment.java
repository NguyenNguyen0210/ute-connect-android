package com.ute.connect.core.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.ute.connect.databinding.FragmentBasePlaceholderBinding;

/**
 * [BASE] Lightweight placeholder base class used by the 20 screens in Sprint 0 (T00).
 * Replace each Fragment's layout and logic with its full implementation during Sprint 1-3.
 */
public abstract class BasePlaceholderFragment extends Fragment {

    private FragmentBasePlaceholderBinding binding;

    protected abstract String getScreenTitle();

    protected abstract String getOwnerAndTaskLabel();

    protected abstract String getScreenDescription();

    protected boolean showBackButton() {
        return true;
    }

    protected boolean showBrandLogo() {
        return false;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentBasePlaceholderBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.tvScreenTitle.setText(getScreenTitle());
        binding.tvOwnerBadge.setText(getOwnerAndTaskLabel());
        binding.tvScreenDesc.setText(getScreenDescription());
        binding.tvBrand.setVisibility(showBrandLogo() ? View.VISIBLE : View.GONE);
        binding.btnBack.setVisibility(showBackButton() ? View.VISIBLE : View.GONE);
        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
