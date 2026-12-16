package com.ute.connect.feature.social.community;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.ute.connect.R;
import com.ute.connect.core.model.Community;
import com.ute.connect.databinding.FragmentCommunitiesBinding;
import com.ute.connect.feature.social.viewmodel.CommunityViewModel;

public class CommunitiesFragment extends Fragment implements CommunityAdapter.CommunityInteractionListener {

    private FragmentCommunitiesBinding binding;
    private CommunityViewModel viewModel;
    private CommunityAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentCommunitiesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(CommunityViewModel.class);
        adapter = new CommunityAdapter(this);

        binding.recyclerViewCommunities.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerViewCommunities.setAdapter(adapter);

        setupListeners();
        observeViewModel();

        viewModel.loadAllCommunities();
        viewModel.loadUserJoinedCommunities();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.loadUserJoinedCommunities();
        }
    }

    private void setupListeners() {
        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());

        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.getFilter().filter(s);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void observeViewModel() {
        viewModel.getCommunities().observe(getViewLifecycleOwner(), communities -> {
            adapter.submitList(communities);

            // Trigger filter if search text exists
            String currentSearch = binding.etSearch.getText() != null ? binding.etSearch.getText().toString() : "";
            if (!currentSearch.isEmpty()) {
                adapter.getFilter().filter(currentSearch);
            }
        });

        viewModel.getJoinedSlugs().observe(getViewLifecycleOwner(), slugs -> {
            adapter.setJoinedSlugs(slugs);
        });

        viewModel.getError().observe(getViewLifecycleOwner(), errorMsg -> {
            if (errorMsg != null && !errorMsg.isEmpty()) {
                Toast.makeText(requireContext(), errorMsg, Toast.LENGTH_SHORT).show();
                viewModel.clearError();
            }
        });
    }

    @Override
    public void onCommunityClick(@NonNull Community community) {
        Bundle args = new Bundle();
        args.putString("communitySlug", community.getSlug());
        Navigation.findNavController(requireView()).navigate(R.id.action_communities_to_communityDetail, args);
    }

    @Override
    public void onJoinClick(@NonNull Community community) {
        viewModel.toggleJoinCommunity(community);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
