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

import com.bumptech.glide.Glide;
import com.ute.connect.R;
import com.ute.connect.core.model.Comment;
import com.ute.connect.core.model.Post;
import com.ute.connect.core.model.User;
import com.ute.connect.core.ui.PostAdapter;
import com.ute.connect.core.utils.Constants;
import com.ute.connect.databinding.FragmentProfileBinding;
import com.ute.connect.feature.social.viewmodel.ProfileViewModel;

import java.util.Locale;

public class ProfileFragment extends Fragment implements
        PostAdapter.PostInteractionListener,
        ProfileCommentAdapter.OnProfileCommentClickListener {

    private FragmentProfileBinding binding;
    private ProfileViewModel viewModel;
    private PostAdapter postAdapter;
    private ProfileCommentAdapter commentAdapter;

    private boolean hasPosts = false;
    private boolean hasComments = false;
    private User currentUser = null;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(ProfileViewModel.class);
        postAdapter = new PostAdapter(this);
        commentAdapter = new ProfileCommentAdapter(this);

        binding.recyclerViewPosts.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerViewPosts.setAdapter(postAdapter);

        binding.recyclerViewComments.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerViewComments.setAdapter(commentAdapter);

        syncTabChip();
        setupListeners();
        observeViewModel();

        viewModel.loadProfileData();
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        if (binding != null) {
            int checkedId = binding.chipGroupProfileTabs.getCheckedChipId();
            viewModel.setCurrentTab(checkedId == R.id.chipTabComments
                    ? ProfileViewModel.ProfileTab.COMMENTS
                    : ProfileViewModel.ProfileTab.POSTS);
            renderCurrentTab();
        }
    }

    private void syncTabChip() {
        if (viewModel.getCurrentTab() == ProfileViewModel.ProfileTab.COMMENTS) {
            binding.chipGroupProfileTabs.check(R.id.chipTabComments);
        } else {
            binding.chipGroupProfileTabs.check(R.id.chipTabPosts);
        }
        renderCurrentTab();
    }

    private void setupListeners() {
        binding.btnEditProfile.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_profile_to_editProfile)
        );

        binding.btnSettings.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_profile_to_settings)
        );

        binding.btnSavedPosts.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_profile_to_saved)
        );

        binding.chipGroupProfileTabs.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.contains(R.id.chipTabComments)) {
                viewModel.setCurrentTab(ProfileViewModel.ProfileTab.COMMENTS);
            } else if (checkedIds.contains(R.id.chipTabPosts)) {
                viewModel.setCurrentTab(ProfileViewModel.ProfileTab.POSTS);
            }
            renderCurrentTab();
        });

        binding.swipeRefreshLayout.setOnRefreshListener(() -> viewModel.loadProfileData());
    }

    private void observeViewModel() {
        viewModel.getUser().observe(getViewLifecycleOwner(), this::bindUserHeader);

        viewModel.getUserPosts().observe(getViewLifecycleOwner(), posts -> {
            hasPosts = posts != null && !posts.isEmpty();
            postAdapter.submitList(posts);
            updateStatsIfNeeded();
            renderCurrentTab();
        });

        viewModel.getUserComments().observe(getViewLifecycleOwner(), comments -> {
            hasComments = comments != null && !comments.isEmpty();
            commentAdapter.submitList(comments);
            updateStatsIfNeeded();
            renderCurrentTab();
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

    private void bindUserHeader(@Nullable User user) {
        if (user == null || binding == null) return;
        currentUser = user;

        String displayName = (user.getDisplayName() != null && !user.getDisplayName().trim().isEmpty())
                ? user.getDisplayName().trim() : Constants.DEMO_DISPLAY_NAME;
        binding.tvDisplayName.setText(displayName);
        binding.tvAvatarInitials.setText(extractInitials(displayName));

        String avatarUrl = user.getAvatarUrl() != null ? user.getAvatarUrl().trim() : "";
        if (!avatarUrl.isEmpty()) {
            binding.ivAvatar.setVisibility(View.VISIBLE);
            binding.tvAvatarInitials.setVisibility(View.GONE);
            Glide.with(this)
                    .load(avatarUrl)
                    .centerCrop()
                    .into(binding.ivAvatar);
        } else {
            binding.ivAvatar.setVisibility(View.GONE);
            binding.tvAvatarInitials.setVisibility(View.VISIBLE);
        }

        String faculty = user.getFaculty() != null ? user.getFaculty().trim() : "";
        if (!faculty.isEmpty()) {
            String facultyLine = faculty.toLowerCase(Locale.ROOT).startsWith("sinh viên")
                    ? faculty
                    : getString(R.string.format_profile_faculty, faculty);
            binding.tvFaculty.setText(facultyLine);
            binding.tvFaculty.setVisibility(View.VISIBLE);
        } else {
            binding.tvFaculty.setText(getString(R.string.format_profile_faculty, Constants.DEMO_FACULTY));
            binding.tvFaculty.setVisibility(View.VISIBLE);
        }

        String bio = user.getBio() != null ? user.getBio().trim() : "";
        if (!bio.isEmpty() && !bio.equalsIgnoreCase(binding.tvFaculty.getText().toString())) {
            binding.tvBio.setText(bio);
            binding.tvBio.setVisibility(View.VISIBLE);
        } else {
            binding.tvBio.setVisibility(View.GONE);
        }

        updateStatsIfNeeded();
    }

    private void updateStatsIfNeeded() {
        if (binding == null) return;
        int loadedPosts = viewModel.getUserPosts().getValue() != null ? viewModel.getUserPosts().getValue().size() : 0;
        int loadedComments = viewModel.getUserComments().getValue() != null ? viewModel.getUserComments().getValue().size() : 0;

        int postCount = currentUser != null && currentUser.getPostCount() > 0
                ? Math.max(currentUser.getPostCount(), loadedPosts)
                : loadedPosts;
        int commentCount = currentUser != null && currentUser.getCommentCount() > 0
                ? Math.max(currentUser.getCommentCount(), loadedComments)
                : loadedComments;

        binding.tvPostCount.setText(getString(R.string.format_profile_post_count, postCount));
        binding.tvCommentCount.setText(getString(R.string.format_profile_comment_count, commentCount));
    }

    private void renderCurrentTab() {
        if (binding == null) return;
        if (viewModel.getCurrentTab() == ProfileViewModel.ProfileTab.COMMENTS) {
            binding.recyclerViewPosts.setVisibility(View.GONE);
            binding.tvEmptyPosts.setVisibility(View.GONE);
            binding.recyclerViewComments.setVisibility(hasComments ? View.VISIBLE : View.GONE);
            binding.tvEmptyComments.setVisibility(hasComments ? View.GONE : View.VISIBLE);
        } else {
            binding.recyclerViewComments.setVisibility(View.GONE);
            binding.tvEmptyComments.setVisibility(View.GONE);
            binding.recyclerViewPosts.setVisibility(hasPosts ? View.VISIBLE : View.GONE);
            binding.tvEmptyPosts.setVisibility(hasPosts ? View.GONE : View.VISIBLE);
        }
    }

    private String extractInitials(String name) {
        if (name == null || name.trim().isEmpty()) return "U";
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, 1).toUpperCase(Locale.ROOT);
        }
        String first = parts[0].substring(0, 1).toUpperCase(Locale.ROOT);
        String last = parts[parts.length - 1].substring(0, 1).toUpperCase(Locale.ROOT);
        return first + last;
    }

    @Override
    public void onPostClick(@NonNull Post post) {
        if (getView() != null && post.getId() != null) {
            Bundle args = new Bundle();
            args.putString(Constants.ARG_POST_ID, post.getId());
            Navigation.findNavController(getView()).navigate(R.id.action_profile_to_postDetail, args);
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
            viewModel.toggleSavePost(post.getId());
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
    public void onCommentClick(@NonNull Comment comment) {
        if (getView() != null && comment.getPostId() != null && !comment.getPostId().isEmpty()) {
            Bundle args = new Bundle();
            args.putString(Constants.ARG_POST_ID, comment.getPostId());
            Navigation.findNavController(getView()).navigate(R.id.action_profile_to_postDetail, args);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
