package com.ute.connect.feature.social.profile;

import android.os.Bundle;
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
import com.ute.connect.core.model.Post;
import com.ute.connect.core.ui.PostAdapter;
import com.ute.connect.core.utils.Constants;
import com.ute.connect.databinding.FragmentSavedPostsBinding;
import com.ute.connect.feature.social.viewmodel.ProfileViewModel;

public class SavedPostsFragment extends Fragment implements PostAdapter.PostInteractionListener {

    private FragmentSavedPostsBinding binding;
    private ProfileViewModel viewModel;
    private PostAdapter postAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentSavedPostsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(ProfileViewModel.class);
        postAdapter = new PostAdapter(this);

        binding.recyclerViewSavedPosts.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerViewSavedPosts.setAdapter(postAdapter);

        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        binding.swipeRefreshLayout.setOnRefreshListener(() -> viewModel.loadSavedPosts());

        observeViewModel();
        viewModel.loadSavedPosts();
    }

    private void observeViewModel() {
        viewModel.getSavedPosts().observe(getViewLifecycleOwner(), posts -> {
            boolean hasPosts = posts != null && !posts.isEmpty();
            binding.recyclerViewSavedPosts.setVisibility(hasPosts ? View.VISIBLE : View.GONE);
            binding.layoutEmptySaved.setVisibility(hasPosts ? View.GONE : View.VISIBLE);
            postAdapter.submitList(posts);
        });

        viewModel.getUserVotes().observe(getViewLifecycleOwner(), votes -> {
            postAdapter.setUserVotes(votes);
        });

        viewModel.getSavedPostIds().observe(getViewLifecycleOwner(), savedIds -> {
            postAdapter.setSavedPostIds(savedIds);
        });

        viewModel.getIsLoading().observe(getViewLifecycleOwner(), isLoading -> {
            binding.swipeRefreshLayout.setRefreshing(Boolean.TRUE.equals(isLoading));
        });

        viewModel.getStatusMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
                viewModel.clearStatusMessage();
            }
        });

        viewModel.getError().observe(getViewLifecycleOwner(), errorMsg -> {
            if (errorMsg != null && !errorMsg.isEmpty()) {
                Toast.makeText(requireContext(), errorMsg, Toast.LENGTH_SHORT).show();
                viewModel.clearError();
            }
        });
    }

    @Override
    public void onPostClick(@NonNull Post post) {
        if (getView() != null && post.getId() != null) {
            Bundle args = new Bundle();
            args.putString(Constants.ARG_POST_ID, post.getId());
            Navigation.findNavController(getView()).navigate(R.id.action_saved_to_postDetail, args);
        }
    }

    @Override
    public void onUpvoteClick(@NonNull Post post) {
        if (post.getId() != null) {
            viewModel.upvotePost(post.getId());
        }
    }

    @Override
    public void onDownvoteClick(@NonNull Post post) {
        if (post.getId() != null) {
            viewModel.downvotePost(post.getId());
        }
    }

    @Override
    public void onSaveClick(@NonNull Post post) {
        if (post.getId() != null) {
            viewModel.unsavePostImmediately(post.getId());
        }
    }

    @Override
    public void onTagClick(@NonNull String tagSlug) {
        if (getView() != null && !tagSlug.trim().isEmpty()) {
            Bundle args = new Bundle();
            args.putString(Constants.ARG_TAG_SLUG, tagSlug);
            Navigation.findNavController(getView()).navigate(R.id.tagDetailFragment, args);
        }
    }

    @Override
    public void onCommunityClick(@NonNull String communitySlug) {
        if (getView() != null && !communitySlug.trim().isEmpty()) {
            Bundle args = new Bundle();
            args.putString(Constants.ARG_COMMUNITY_SLUG, communitySlug);
            Navigation.findNavController(getView()).navigate(R.id.communityDetailFragment, args);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
