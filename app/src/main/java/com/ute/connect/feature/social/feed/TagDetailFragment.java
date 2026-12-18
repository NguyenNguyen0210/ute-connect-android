package com.ute.connect.feature.social.feed;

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
import com.ute.connect.core.model.Tag;
import com.ute.connect.core.ui.PostAdapter;
import com.ute.connect.core.utils.Constants;
import com.ute.connect.databinding.FragmentTagDetailBinding;
import com.ute.connect.feature.social.viewmodel.TagDetailViewModel;

import java.util.Locale;

public class TagDetailFragment extends Fragment implements PostAdapter.PostInteractionListener {

    private FragmentTagDetailBinding binding;
    private TagDetailViewModel viewModel;
    private PostAdapter postAdapter;

    private String tagSlug = "";
    private Tag currentTag = null;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentTagDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getArguments() != null) {
            String argSlug = getArguments().getString(Constants.ARG_TAG_SLUG);
            if (argSlug != null && !argSlug.trim().isEmpty()) {
                tagSlug = argSlug.trim().toLowerCase(Locale.ROOT);
            }
        }

        viewModel = new ViewModelProvider(this).get(TagDetailViewModel.class);
        postAdapter = new PostAdapter(this);

        binding.recyclerViewPosts.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerViewPosts.setAdapter(postAdapter);

        if (tagSlug.isEmpty()) {
            binding.tvToolbarTitle.setText(R.string.error_tag_not_found);
            binding.tvTagCode.setText(R.string.error_tag_not_found);
            binding.tvCourseBadge.setVisibility(View.GONE);
            binding.tvTagTitle.setVisibility(View.GONE);
            binding.tvTagPostCount.setVisibility(View.GONE);
            binding.tvVerifiedNote.setVisibility(View.GONE);
            binding.chipGroupFilter.setVisibility(View.GONE);
            binding.recyclerViewPosts.setVisibility(View.GONE);
            binding.tvEmptyPosts.setText(R.string.error_tag_not_found);
            binding.tvEmptyPosts.setVisibility(View.VISIBLE);
            binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
            return;
        }

        // Hiển thị tiêu đề sơ bộ ngay khi mở màn hình
        String initialCode = tagSlug.toUpperCase(Locale.ROOT);
        binding.tvToolbarTitle.setText(getString(R.string.format_tag_toolbar_title, initialCode));
        binding.tvTagCode.setText("# " + initialCode);

        syncFilterChip();
        setupListeners();
        observeViewModel();

        viewModel.loadTagAndPosts(tagSlug);
    }

    private void syncFilterChip() {
        TagDetailViewModel.PostTypeFilter filter = viewModel.getCurrentFilter();
        if (filter == TagDetailViewModel.PostTypeFilter.DISCUSSION) {
            binding.chipGroupFilter.check(R.id.chipFilterDiscussion);
        } else if (filter == TagDetailViewModel.PostTypeFilter.QA) {
            binding.chipGroupFilter.check(R.id.chipFilterQA);
        } else {
            binding.chipGroupFilter.check(R.id.chipFilterAll);
        }
    }

    private void setupListeners() {
        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());

        binding.chipGroupFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.contains(R.id.chipFilterDiscussion)) {
                viewModel.setFilter(TagDetailViewModel.PostTypeFilter.DISCUSSION);
            } else if (checkedIds.contains(R.id.chipFilterQA)) {
                viewModel.setFilter(TagDetailViewModel.PostTypeFilter.QA);
            } else if (checkedIds.contains(R.id.chipFilterAll)) {
                viewModel.setFilter(TagDetailViewModel.PostTypeFilter.ALL);
            }
        });

        binding.swipeRefreshLayout.setOnRefreshListener(() -> viewModel.refresh());
    }

    private void observeViewModel() {
        viewModel.getTag().observe(getViewLifecycleOwner(), this::bindTagBanner);

        viewModel.getPosts().observe(getViewLifecycleOwner(), posts -> {
            boolean hasPosts = posts != null && !posts.isEmpty();
            binding.recyclerViewPosts.setVisibility(hasPosts ? View.VISIBLE : View.GONE);
            binding.tvEmptyPosts.setVisibility(hasPosts ? View.GONE : View.VISIBLE);
            postAdapter.submitList(posts);

            // Nếu thẻ tùy chỉnh chưa có postCount trên Firestore và đang ở lọc Tất cả -> dùng số bài thực tế
            if (currentTag != null && currentTag.getPostCount() <= 0
                    && viewModel.getCurrentFilter() == TagDetailViewModel.PostTypeFilter.ALL) {
                int actualCount = posts != null ? posts.size() : 0;
                binding.tvTagPostCount.setText(getString(R.string.format_tag_post_count, actualCount));
            }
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

        viewModel.getError().observe(getViewLifecycleOwner(), errorMsg -> {
            if (errorMsg != null && !errorMsg.isEmpty()) {
                Toast.makeText(requireContext(), errorMsg, Toast.LENGTH_SHORT).show();
                viewModel.clearError();
            }
        });
    }

    private void bindTagBanner(@Nullable Tag tag) {
        if (tag == null || binding == null) return;
        currentTag = tag;

        String displayCode = (tag.getCode() != null && !tag.getCode().trim().isEmpty())
                ? tag.getCode().trim()
                : (tag.getSlug() != null ? tag.getSlug().toUpperCase(Locale.ROOT) : tagSlug.toUpperCase(Locale.ROOT));

        binding.tvToolbarTitle.setText(getString(R.string.format_tag_toolbar_title, displayCode));
        binding.tvTagCode.setText("# " + displayCode);

        boolean showCourseBadge = tag.isVerified() || tag.isCourseTag();
        binding.tvCourseBadge.setVisibility(showCourseBadge ? View.VISIBLE : View.GONE);

        String title = tag.getTitle() != null ? tag.getTitle().trim() : "";
        if (!title.isEmpty()) {
            binding.tvTagTitle.setText(title);
            binding.tvTagTitle.setVisibility(View.VISIBLE);
        } else {
            binding.tvTagTitle.setVisibility(View.GONE);
        }

        int displayCount = tag.getPostCount();
        if (displayCount <= 0 && viewModel.getPosts().getValue() != null) {
            displayCount = viewModel.getPosts().getValue().size();
        }
        binding.tvTagPostCount.setText(getString(R.string.format_tag_post_count, displayCount));

        binding.tvVerifiedNote.setVisibility(tag.isVerified() ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onPostClick(@NonNull Post post) {
        if (getView() != null && post.getId() != null) {
            Bundle args = new Bundle();
            args.putString(Constants.ARG_POST_ID, post.getId());
            Navigation.findNavController(getView()).navigate(R.id.action_tagDetail_to_postDetail, args);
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
    public void onTagClick(@NonNull String clickedTagSlug) {
        if (clickedTagSlug.trim().isEmpty()) return;
        String normalized = clickedTagSlug.trim().toLowerCase(Locale.ROOT);
        if (!normalized.equalsIgnoreCase(tagSlug)) {
            tagSlug = normalized;
            viewModel.loadTagAndPosts(tagSlug);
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
